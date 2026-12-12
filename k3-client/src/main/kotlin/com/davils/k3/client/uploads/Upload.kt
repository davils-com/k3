/*
 * Copyright 2026 Davils
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.davils.k3.client.uploads

import com.davils.k3.auth.request.Method
import com.davils.k3.auth.request.QueryParameter
import com.davils.k3.client.internal.engine.Bodies
import com.davils.k3.client.internal.engine.HeadReader
import com.davils.k3.client.internal.engine.Headers
import com.davils.k3.client.internal.engine.Pages
import com.davils.k3.client.internal.engine.PartChecksums
import com.davils.k3.client.internal.execution.Codec
import com.davils.k3.client.internal.execution.Content
import com.davils.k3.client.internal.execution.Executor
import com.davils.k3.client.internal.execution.Request
import com.davils.k3.client.internal.execution.Safety
import com.davils.k3.client.objects.Body
import com.davils.k3.client.objects.CopySource
import com.davils.k3.core.checksum.ChecksumAlgorithm
import com.davils.k3.core.contract.multipart.CompleteMultipartUpload
import com.davils.k3.core.contract.multipart.CompletedUpload
import com.davils.k3.core.contract.multipart.CopiedPart
import com.davils.k3.core.contract.multipart.PartListing
import com.davils.k3.core.contract.multipart.PartSummary
import com.davils.k3.core.encryption.Encryption
import com.davils.k3.core.failure.Failure
import com.davils.k3.core.model.BucketName
import com.davils.k3.core.model.ETag
import com.davils.k3.core.model.ObjectKey
import com.davils.k3.core.model.PartNumber
import com.davils.k3.core.model.UploadId
import com.davils.kore.core.outcome.Outcome
import com.davils.kore.core.outcome.flatMap
import kotlinx.coroutines.flow.Flow

private const val UPLOAD_ID: String = "uploadId"
private const val PART_NUMBER: String = "partNumber"
private const val ETAG: String = "etag"
private const val XML: String = "application/xml"
private const val NO_TAG: String = "S3 named no entity tag for the part"

/**
 * One multipart upload: send its parts in any order and at the same time, then complete or abort it. An upload that
 * is neither completed nor aborted keeps its parts, and S3 bills them, until a lifecycle rule removes them.
 *
 * Every function is safe to call from several coroutines at once.
 *
 * @property bucket the bucket.
 * @property key the key of the object.
 * @property uploadId the id S3 gave the upload.
 * @property checksum the checksum every part carries.
 * @since 1.0.0
 */
public class Upload internal constructor(
    public val bucket: BucketName,
    public val key: ObjectKey,
    public val uploadId: UploadId,
    public val checksum: ChecksumAlgorithm,
    private val customerKey: Encryption.CustomerKey?,
    private val executor: Executor,
) {
    /**
     * Sends the part [number]; every part but the last holds at least 5 MiB. Sending a number again replaces the
     * part.
     *
     * @param number the number of the part.
     * @param body the content of the part.
     * @return the part to name on completion, or the failure.
     * @since 1.0.0
     */
    public suspend fun uploadPart(number: PartNumber, body: Body): Outcome<UploadedPart, Failure> {
        val request = Request(
            operation = "UploadPart",
            method = Method.Put,
            safety = Safety.Idempotent,
            bucket = bucket,
            key = key,
            query = partQuery(number),
            headers = Bodies.checksumOf(body, checksum) + Headers.customer(customerKey, isCopySource = false),
            content = Bodies.contentOf(body, checksum),
        )
        return executor.run(request) { answer ->
            val eTag = answer.header(ETAG)?.let(ETag::parseOrNull)
            val sent = HeadReader.checksumsOf(answer).firstOrNull { found -> found.algorithm == checksum }
            eTag?.let { found -> Outcome.Success(UploadedPart(number, found, sent)) }
                ?: Outcome.Failure(Failure.Malformed(NO_TAG))
        }
    }

    /**
     * Copies [source], or the bytes [range] of it, into the part [number].
     *
     * @param number the number of the part.
     * @param source the object to copy.
     * @param range the bytes to copy, from the first to the last included, or `null` for all.
     * @return the part to name on completion, or the failure.
     * @since 1.0.0
     */
    public suspend fun copyPart(
        number: PartNumber,
        source: CopySource,
        range: LongRange? = null,
    ): Outcome<UploadedPart, Failure> {
        val headers = mapOf(COPY_SOURCE to Headers.copySource(source.bucket, source.key, source.versionId)) +
            Headers.conditions(source.conditions, prefix = Headers.COPY_PREFIX) +
            Headers.customer(source.customerKey, isCopySource = true) +
            Headers.customer(customerKey, isCopySource = false) +
            Headers.optional(COPY_RANGE to range?.let { found -> "bytes=${found.first}-${found.last}" })
        val request = Request(
            operation = "UploadPartCopy",
            method = Method.Put,
            safety = Safety.Idempotent,
            bucket = bucket,
            key = key,
            query = partQuery(number),
            headers = headers,
        )
        return executor.decoded(request, CopiedPart.serializer()).flatMap { copied -> partOf(number, copied) }
    }

    /**
     * Completes the upload from [parts], which S3 joins in the order of their numbers. An error S3 reports in an
     * answer with status 200 is a failure.
     *
     * @param parts the parts, each number once.
     * @return what S3 answered, or the failure; no parts or a number named twice fail with `Failure.Refused` before
     *   anything is sent.
     * @since 1.0.0
     */
    public suspend fun complete(parts: List<UploadedPart>): Outcome<CompletedUpload, Failure> {
        val numbers = parts.map { part -> part.number }
        if (parts.isEmpty() || numbers.toSet().size != numbers.size) {
            return Outcome.Failure(Failure.Refused("a completion names at least one part and each number once"))
        }
        val sorted = parts.sortedBy { part -> part.number }
        val document = Codec.encode(
            CompleteMultipartUpload.serializer(),
            CompleteMultipartUpload(sorted.map(PartChecksums::completed)),
        )
        val request = Request(
            operation = "CompleteMultipartUpload",
            method = Method.Post,
            safety = Safety.Idempotent,
            bucket = bucket,
            key = key,
            query = listOf(QueryParameter(name = UPLOAD_ID, value = uploadId.value)),
            headers = Headers.customer(customerKey, isCopySource = false),
            content = Content.Bytes(document, XML),
        )
        return executor.decoded(request, CompletedUpload.serializer())
    }

    /**
     * Aborts the upload and lets S3 delete its parts.
     *
     * @return nothing, or the failure.
     * @since 1.0.0
     */
    public suspend fun abort(): Outcome<Unit, Failure> {
        val request = Request(
            operation = "AbortMultipartUpload",
            method = Method.Delete,
            safety = Safety.Idempotent,
            bucket = bucket,
            key = key,
            query = listOf(QueryParameter(name = UPLOAD_ID, value = uploadId.value)),
        )
        return executor.run(request) { Outcome.Success(Unit) }
    }

    /**
     * Lists the parts S3 holds, page by page as the flow is collected.
     *
     * @return the parts; a failure ends the flow as its last element.
     * @since 1.0.0
     */
    public fun parts(): Flow<Outcome<PartSummary, Failure>> = Pages.of<PartListing, PartSummary, Int>(
        fetch = { marker -> partPage(marker) },
        items = { listing -> listing.parts },
        next = { listing -> listing.nextPartNumberMarker?.takeIf { listing.isTruncated == true } },
    )

    override fun toString(): String = "Upload(bucket=${bucket.value}, uploadId=${uploadId.value})"

    private suspend fun partPage(marker: Int?): Outcome<PartListing, Failure> {
        val query = listOfNotNull(
            QueryParameter(name = UPLOAD_ID, value = uploadId.value),
            marker?.let { found -> QueryParameter(name = "part-number-marker", value = found.toString()) },
        )
        val request = Request(
            operation = "ListParts",
            method = Method.Get,
            safety = Safety.ReadOnly,
            bucket = bucket,
            key = key,
            query = query,
            headers = Headers.customer(customerKey, isCopySource = false),
        )
        return executor.decoded(request, PartListing.serializer())
    }

    private fun partQuery(number: PartNumber): List<QueryParameter> = listOf(
        QueryParameter(name = PART_NUMBER, value = number.value.toString()),
        QueryParameter(name = UPLOAD_ID, value = uploadId.value),
    )

    private fun partOf(number: PartNumber, copied: CopiedPart): Outcome<UploadedPart, Failure> {
        val eTag = copied.eTag ?: return Outcome.Failure(Failure.Malformed(NO_TAG))
        return Outcome.Success(UploadedPart(number, eTag, PartChecksums.copied(copied, checksum)))
    }

    private companion object {
        private const val COPY_SOURCE: String = "x-amz-copy-source"
        private const val COPY_RANGE: String = "x-amz-copy-source-range"
    }
}

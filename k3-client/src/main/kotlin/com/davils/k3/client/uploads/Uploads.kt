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
import com.davils.k3.client.internal.engine.Headers
import com.davils.k3.client.internal.engine.ListingKeys
import com.davils.k3.client.internal.engine.Pages
import com.davils.k3.client.internal.execution.Content
import com.davils.k3.client.internal.execution.Executor
import com.davils.k3.client.internal.execution.Request
import com.davils.k3.client.internal.execution.Safety
import com.davils.k3.core.checksum.ChecksumAlgorithm
import com.davils.k3.core.contract.multipart.InitiatedUpload
import com.davils.k3.core.contract.multipart.UploadListing
import com.davils.k3.core.contract.multipart.UploadSummary
import com.davils.k3.core.encryption.Encryption
import com.davils.k3.core.failure.Failure
import com.davils.k3.core.model.BucketName
import com.davils.k3.core.model.ObjectKey
import com.davils.k3.core.model.UploadId
import com.davils.kore.core.outcome.Outcome
import com.davils.kore.core.outcome.flatMap
import com.davils.kore.core.outcome.map
import kotlinx.coroutines.flow.Flow
import kotlinx.io.bytestring.ByteString

/**
 * The multipart uploads of one bucket: start, resume and list them.
 *
 * Every function is safe to call from several coroutines at once.
 *
 * @property bucket the bucket.
 * @since 1.0.0
 */
public class Uploads internal constructor(public val bucket: BucketName, private val executor: Executor) {
    /**
     * Starts a multipart upload of the object [key]. It is retried only when it provably never reached S3, because
     * every start makes a new upload.
     *
     * @param key the key.
     * @param options how the object is written.
     * @return the upload, or the failure.
     * @since 1.0.0
     */
    public suspend fun start(key: ObjectKey, options: UploadOptions = UploadOptions()): Outcome<Upload, Failure> {
        val stored = Headers.Stored(
            metadata = options.metadata,
            tags = options.tags,
            lock = options.lock,
            encryption = options.encryption,
            storageClass = options.storageClass,
            cacheControl = options.cacheControl,
            contentDisposition = options.contentDisposition,
            contentEncoding = options.contentEncoding,
            contentLanguage = options.contentLanguage,
        )
        val request = Request(
            operation = "CreateMultipartUpload",
            method = Method.Post,
            safety = Safety.Unsafe,
            bucket = bucket,
            key = key,
            query = listOf(QueryParameter(UPLOADS_QUERY)),
            headers = Headers.stored(stored) + (CHECKSUM_ALGORITHM to options.checksum.wireName),
            content = Content.Bytes(ByteString(), options.mediaType?.toString()),
        )
        val customerKey = options.encryption as? Encryption.CustomerKey
        return executor.decoded(request, InitiatedUpload.serializer()).map { initiated ->
            Upload(
                bucket = bucket,
                key = key,
                uploadId = initiated.uploadId,
                checksum = options.checksum,
                customerKey = customerKey,
                executor = executor,
            )
        }
    }

    /**
     * The upload [uploadId] of the object [key], to go on with it, for example after a restart. Nothing is sent.
     *
     * @param key the key.
     * @param uploadId the id of the upload.
     * @param checksum the checksum the upload was started with.
     * @param customerKey the key the object is encrypted with by the customer, or `null`.
     * @return the upload.
     * @since 1.0.0
     */
    public fun resume(
        key: ObjectKey,
        uploadId: UploadId,
        checksum: ChecksumAlgorithm = ChecksumAlgorithm.Crc32c,
        customerKey: Encryption.CustomerKey? = null,
    ): Upload = Upload(
        bucket = bucket,
        key = key,
        uploadId = uploadId,
        checksum = checksum,
        customerKey = customerKey,
        executor = executor,
    )

    /**
     * Lists the uploads in progress, page by page as the flow is collected.
     *
     * @param prefix only uploads of keys that start with it, or `null` for all.
     * @return the uploads; a failure ends the flow as its last element.
     * @since 1.0.0
     */
    public fun list(prefix: String? = null): Flow<Outcome<UploadSummary, Failure>> =
        Pages.of<UploadPage, UploadSummary, Pair<String, String?>>(
            fetch = { marker -> page(prefix, marker) },
            items = { page -> page.uploads },
            next = { page -> page.next },
        )

    override fun toString(): String = "Uploads(${bucket.value})"

    private suspend fun page(prefix: String?, marker: Pair<String, String?>?): Outcome<UploadPage, Failure> {
        val query = listOfNotNull(
            QueryParameter(UPLOADS_QUERY),
            QueryParameter(name = "encoding-type", value = ListingKeys.ENCODING),
            prefix?.let { found -> QueryParameter(name = "prefix", value = found) },
            marker?.let { (key, _) -> QueryParameter(name = "key-marker", value = key) },
            marker?.second?.let { id -> QueryParameter(name = "upload-id-marker", value = id) },
        )
        val request = Request(
            operation = "ListMultipartUploads",
            method = Method.Get,
            safety = Safety.ReadOnly,
            bucket = bucket,
            query = query,
        )
        return executor.decoded(request, UploadListing.serializer()).flatMap(::pageOf)
    }

    private fun pageOf(listing: UploadListing): Outcome<UploadPage, Failure> {
        val encoding = listing.encodingType
        val uploads = listing.uploads.map { summary -> ListingKeys.upload(summary, encoding) }
        val nextKey = listing.nextKeyMarker?.takeIf { listing.isTruncated == true }
        val decodedKey = nextKey?.let { key -> ListingKeys.text(text = key, encodingType = encoding) }
        val next = decodedKey?.let { key -> key to listing.nextUploadIdMarker }
        return ListingKeys.all(uploads).map { decoded -> UploadPage(decoded, next) }
    }

    private data class UploadPage(val uploads: List<UploadSummary>, val next: Pair<String, String?>?)

    private companion object {
        private const val UPLOADS_QUERY: String = "uploads"
        private const val CHECKSUM_ALGORITHM: String = "x-amz-checksum-algorithm"
    }
}

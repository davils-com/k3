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

@file:OptIn(DavilsInternal::class)

package com.davils.k3.client.internal.engine

import com.davils.k3.auth.request.Method
import com.davils.k3.auth.request.QueryParameter
import com.davils.k3.client.internal.execution.Answer
import com.davils.k3.client.internal.execution.Content
import com.davils.k3.client.internal.execution.Executor
import com.davils.k3.client.internal.execution.Request
import com.davils.k3.client.internal.execution.Safety
import com.davils.k3.client.objects.Body
import com.davils.k3.client.objects.CopyOptions
import com.davils.k3.client.objects.CopySource
import com.davils.k3.client.objects.PutOptions
import com.davils.k3.client.objects.PutResult
import com.davils.k3.client.objects.RenameOptions
import com.davils.k3.core.contract.multipart.CopiedObject
import com.davils.k3.core.encoding.UriEncoding
import com.davils.k3.core.failure.Failure
import com.davils.k3.core.model.BucketName
import com.davils.k3.core.model.ETag
import com.davils.k3.core.model.ObjectKey
import com.davils.kore.core.annotation.DavilsInternal
import com.davils.kore.core.outcome.Outcome

private const val ANY: String = "*"
private const val REPLACE: String = "REPLACE"

internal class ObjectWrites(private val bucket: BucketName, private val executor: Executor) {
    suspend fun put(key: ObjectKey, body: Body, options: PutOptions): Outcome<PutResult, Failure> {
        val isConditional = options.isCreateOnly || options.ifMatch != null
        val request = Request(
            operation = "PutObject",
            method = Method.Put,
            safety = Safety.Unsafe.takeIf { isConditional } ?: Safety.Idempotent,
            bucket = bucket,
            key = key,
            headers = headersOf(options) + checksumOf(body, options),
            content = contentOf(body, options),
        )
        return executor.run(request) { answer -> Outcome.Success(resultOf(answer, options)) }
    }

    suspend fun copy(key: ObjectKey, source: CopySource, options: CopyOptions): Outcome<CopiedObject, Failure> {
        val metadata = options.metadata?.let { found -> Headers.metadata(found) + (METADATA_DIRECTIVE to REPLACE) }
        val tags = options.tags?.let { found -> Headers.tagging(found) + (TAGGING_DIRECTIVE to REPLACE) }
        val headers = mapOf(COPY_SOURCE to Headers.copySource(source.bucket, source.key, source.versionId)) +
            Headers.conditions(source.conditions, prefix = Headers.COPY_PREFIX) +
            Headers.customer(source.customerKey, isCopySource = true) +
            metadata.orEmpty() +
            tags.orEmpty() +
            Headers.lock(options.lock) +
            Headers.encryption(options.encryption) +
            Headers.optional(
                STORAGE_CLASS to options.storageClass?.value,
                CHECKSUM_ALGORITHM to options.checksum?.wireName,
            )
        val request = Request(
            operation = "CopyObject",
            method = Method.Put,
            safety = Safety.Idempotent,
            bucket = bucket,
            key = key,
            headers = headers,
        )
        return executor.decoded(request, CopiedObject.serializer())
    }

    suspend fun rename(key: ObjectKey, source: ObjectKey, options: RenameOptions): Outcome<Unit, Failure> {
        val headers = mapOf(RENAME_SOURCE to UriEncoding.path(bucket.value + SLASH + source.value)) +
            Headers.conditions(options.conditions) +
            Headers.conditions(options.sourceConditions, prefix = Headers.RENAME_PREFIX) +
            Headers.optional(IDEMPOTENCY_HEADER to options.clientToken)
        val request = Request(
            operation = "RenameObject",
            method = Method.Put,
            safety = Safety.Idempotent.takeIf { options.clientToken != null } ?: Safety.Unsafe,
            bucket = bucket,
            key = key,
            query = listOf(QueryParameter("renameObject")),
            headers = headers,
        )
        return executor.run(request) { Outcome.Success(Unit) }
    }

    private fun headersOf(options: PutOptions): Map<String, String> {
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
        val conditions = Headers.optional(
            "if-none-match" to ANY.takeIf { options.isCreateOnly },
            "if-match" to options.ifMatch?.quoted,
        )
        return Headers.stored(stored) + conditions
    }

    private fun checksumOf(body: Body, options: PutOptions): Map<String, String> =
        Bodies.checksumOf(body, options.checksum)

    private fun contentOf(body: Body, options: PutOptions): Content = Bodies.contentOf(body, options.checksum)

    private fun resultOf(answer: Answer, options: PutOptions): PutResult = PutResult(
        eTag = answer.header(ETAG)?.let(ETag::parseOrNull),
        versionId = HeadReader.versionOf(answer),
        checksum = HeadReader.checksumsOf(answer).firstOrNull { checksum -> checksum.algorithm == options.checksum },
    )

    private companion object {
        private const val ETAG: String = "etag"
        private const val COPY_SOURCE: String = "x-amz-copy-source"
        private const val METADATA_DIRECTIVE: String = "x-amz-metadata-directive"
        private const val TAGGING_DIRECTIVE: String = "x-amz-tagging-directive"
        private const val STORAGE_CLASS: String = "x-amz-storage-class"
        private const val CHECKSUM_ALGORITHM: String = "x-amz-checksum-algorithm"
        private const val RENAME_SOURCE: String = "x-amz-rename-source"
        private const val IDEMPOTENCY_HEADER: String = "x-amz-client-token"
        private const val SLASH: String = "/"
    }
}

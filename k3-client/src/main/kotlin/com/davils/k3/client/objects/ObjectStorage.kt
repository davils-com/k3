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

package com.davils.k3.client.objects

import com.davils.k3.auth.request.Method
import com.davils.k3.auth.request.QueryParameter
import com.davils.k3.client.internal.engine.Documents
import com.davils.k3.client.internal.engine.Headers
import com.davils.k3.client.internal.engine.Queries
import com.davils.k3.client.internal.execution.Executor
import com.davils.k3.client.internal.execution.Request
import com.davils.k3.client.internal.execution.Safety
import com.davils.k3.client.internal.select.SelectEvents
import com.davils.k3.core.contract.attributes.ObjectAttributes
import com.davils.k3.core.contract.restore.RestoreRequest
import com.davils.k3.core.contract.select.SelectRequest
import com.davils.k3.core.failure.Failure
import com.davils.k3.core.model.BucketName
import com.davils.k3.core.model.ObjectKey
import com.davils.k3.core.model.VersionId
import com.davils.kore.core.outcome.Outcome
import kotlinx.coroutines.flow.Flow
import kotlinx.io.bytestring.ByteString

/**
 * What S3 keeps about the objects of one bucket beyond their content: attributes, the restoration of archived objects,
 * S3 Select and torrents.
 *
 * Every function is safe to call from several coroutines at once.
 *
 * @property bucket the bucket.
 * @since 1.0.0
 */
public class ObjectStorage internal constructor(public val bucket: BucketName, private val executor: Executor) {
    /**
     * Reads the entity tag, checksum, parts, storage class and size of the object [key] without its content.
     *
     * @param key the key.
     * @param options which version and which parts.
     * @return the attributes, or the failure.
     * @since 1.0.0
     */
    public suspend fun attributes(
        key: ObjectKey,
        options: AttributeOptions = AttributeOptions(),
    ): Outcome<ObjectAttributes, Failure> {
        val headers = mapOf(ATTRIBUTES_HEADER to ATTRIBUTES) +
            Headers.customer(options.customerKey, isCopySource = false) +
            Headers.optional(
                "x-amz-max-parts" to options.maximumParts?.toString(),
                "x-amz-part-number-marker" to options.partNumberMarker?.toString(),
            )
        val request = Request(
            operation = "GetObjectAttributes",
            method = Method.Get,
            safety = Safety.ReadOnly,
            bucket = bucket,
            key = key,
            query = Queries.of("attributes", options.versionId),
            headers = headers,
        )
        return executor.decoded(request, ObjectAttributes.serializer())
    }

    /**
     * Restores a temporary copy of the archived object [key], or extends the life of a copy that exists.
     *
     * @param key the key.
     * @param request how long and how fast.
     * @param versionId the version, or `null` for the current one.
     * @return whether the restoration started or the object was restored already, or the failure.
     * @since 1.0.0
     */
    public suspend fun restore(
        key: ObjectKey,
        request: RestoreRequest,
        versionId: VersionId? = null,
    ): Outcome<Restoration, Failure> {
        val document = Documents.xml(RestoreRequest.serializer(), request)
        val restore = Request(
            operation = "RestoreObject",
            method = Method.Post,
            safety = Safety.Idempotent,
            bucket = bucket,
            key = key,
            query = Queries.of("restore", versionId),
            headers = document.headers,
            content = document.content,
        )
        return executor.run(restore) { answer ->
            Outcome.Success(Restoration.Started.takeIf { answer.status == ACCEPTED } ?: Restoration.Restored)
        }
    }

    /**
     * Runs the SQL expression of [request] over the object [key] and hands the events of the result to [consume] as
     * they arrive. The events are checked against their checksums; an error S3 reports in the stream, a damaged event
     * or a stream that ends before [SelectEvent.End] ends the call with a failure. A selection is never retried once
     * it reached S3.
     *
     * @param T what [consume] returns.
     * @param key the key.
     * @param request the expression and the formats of input and output.
     * @param consume reads the events; it runs once, in the coroutine of the call.
     * @return what [consume] returned, or the failure.
     * @since 1.0.0
     */
    public suspend fun <T> select(
        key: ObjectKey,
        request: SelectRequest,
        consume: suspend (Flow<SelectEvent>) -> T,
    ): Outcome<T, Failure> {
        val document = Documents.xml(SelectRequest.serializer(), request)
        val selection = Request(
            operation = "SelectObjectContent",
            method = Method.Post,
            safety = Safety.Unsafe,
            bucket = bucket,
            key = key,
            query = listOf(QueryParameter("select"), QueryParameter(name = "select-type", value = SELECT_TYPE)),
            headers = document.headers,
            content = document.content,
        )
        return executor.streamed(selection, isVerified = false) { _, chunks -> consume(SelectEvents.of(chunks)) }
    }

    /**
     * Reads the torrent file of the object [key].
     *
     * @param key the key.
     * @param versionId the version, or `null` for the current one.
     * @return the torrent file, or the failure.
     * @since 1.0.0
     */
    public suspend fun torrent(key: ObjectKey, versionId: VersionId? = null): Outcome<ByteString, Failure> {
        val request = Request(
            operation = "GetObjectTorrent",
            method = Method.Get,
            safety = Safety.ReadOnly,
            bucket = bucket,
            key = key,
            query = Queries.of("torrent", versionId),
        )
        return executor.run(request) { answer -> Outcome.Success(answer.content) }
    }

    override fun toString(): String = "ObjectStorage(${bucket.value})"

    private companion object {
        private const val ATTRIBUTES_HEADER: String = "x-amz-object-attributes"
        private const val ATTRIBUTES: String = "ETag,Checksum,ObjectParts,StorageClass,ObjectSize"
        private const val ACCEPTED: Int = 202
        private const val SELECT_TYPE: String = "2"
    }
}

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

package com.davils.k3.client.presign

import com.davils.k3.auth.request.Method
import com.davils.k3.auth.request.QueryParameter
import com.davils.k3.auth.signing.PresignedRequest
import com.davils.k3.client.internal.engine.Headers
import com.davils.k3.client.internal.execution.Executor
import com.davils.k3.client.internal.execution.Request
import com.davils.k3.client.internal.execution.Safety
import com.davils.k3.core.failure.Failure
import com.davils.k3.core.model.BucketName
import com.davils.k3.core.model.ObjectKey
import com.davils.k3.core.model.PartNumber
import com.davils.k3.core.model.UploadId
import com.davils.k3.core.model.VersionId
import com.davils.kore.core.outcome.Outcome
import kotlin.time.Duration
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.seconds

/**
 * Presigns requests on the objects of one bucket, so that a party without credentials can make them until they
 * expire.
 *
 * A presigned URL grants what it names to whoever holds it: hand it over a protected channel, keep it short-lived and
 * never log it. The URL is signed with the credentials resolved now; temporary credentials end its validity when they
 * expire, even before its own expiry. Every function is safe to call from several coroutines at once.
 *
 * @property bucket the bucket.
 * @since 1.0.0
 */
public class Presigner internal constructor(public val bucket: BucketName, private val executor: Executor) {
    /**
     * Presigns a read of the object [key].
     *
     * @param key the key.
     * @param expiresIn how long the URL stays valid, from 1 second to 7 days.
     * @param versionId the version, or `null` for the current one.
     * @return the request, or the failure; a validity outside 1 second to 7 days fails with `Failure.Refused`.
     * @since 1.0.0
     */
    public suspend fun get(
        key: ObjectKey,
        expiresIn: Duration,
        versionId: VersionId? = null,
    ): Outcome<PresignedRequest, Failure> = presigned(
        method = Method.Get,
        key = key,
        expiresIn = expiresIn,
        query = versionQuery(versionId),
    )

    /**
     * Presigns a read of the head of the object [key].
     *
     * @param key the key.
     * @param expiresIn how long the URL stays valid, from 1 second to 7 days.
     * @return the request, or the failure.
     * @since 1.0.0
     */
    public suspend fun head(key: ObjectKey, expiresIn: Duration): Outcome<PresignedRequest, Failure> =
        presigned(method = Method.Head, key = key, expiresIn = expiresIn, query = emptyList())

    /**
     * Presigns a write of the object [key]. The headers of the result must be sent with the request.
     *
     * @param key the key.
     * @param expiresIn how long the URL stays valid, from 1 second to 7 days.
     * @return the request, or the failure.
     * @since 1.0.0
     */
    public suspend fun put(key: ObjectKey, expiresIn: Duration): Outcome<PresignedRequest, Failure> =
        presigned(method = Method.Put, key = key, expiresIn = expiresIn, query = emptyList())

    /**
     * Presigns a delete of the object [key].
     *
     * @param key the key.
     * @param expiresIn how long the URL stays valid, from 1 second to 7 days.
     * @param versionId the version, or `null` for the current one.
     * @return the request, or the failure.
     * @since 1.0.0
     */
    public suspend fun delete(
        key: ObjectKey,
        expiresIn: Duration,
        versionId: VersionId? = null,
    ): Outcome<PresignedRequest, Failure> = presigned(
        method = Method.Delete,
        key = key,
        expiresIn = expiresIn,
        query = versionQuery(versionId),
    )

    /**
     * Presigns the upload of the part [number] of the upload [uploadId].
     *
     * @param key the key.
     * @param uploadId the upload.
     * @param number the number of the part.
     * @param expiresIn how long the URL stays valid, from 1 second to 7 days.
     * @return the request, or the failure.
     * @since 1.0.0
     */
    public suspend fun uploadPart(
        key: ObjectKey,
        uploadId: UploadId,
        number: PartNumber,
        expiresIn: Duration,
    ): Outcome<PresignedRequest, Failure> {
        val query = listOf(
            QueryParameter(name = "partNumber", value = number.value.toString()),
            QueryParameter(name = "uploadId", value = uploadId.value),
        )
        return presigned(method = Method.Put, key = key, expiresIn = expiresIn, query = query)
    }

    override fun toString(): String = "Presigner(${bucket.value})"

    private suspend fun presigned(
        method: Method,
        key: ObjectKey,
        expiresIn: Duration,
        query: List<QueryParameter>,
    ): Outcome<PresignedRequest, Failure> {
        if (expiresIn !in validity) {
            return Outcome.Failure(
                Failure.Refused("a presigned URL is valid 1 second to 7 days"),
            )
        }
        val request = Request(
            operation = "Presign",
            method = method,
            safety = Safety.ReadOnly,
            bucket = bucket,
            key = key,
            query = query,
        )
        return executor.presign(request, expiresIn)
    }

    private fun versionQuery(versionId: VersionId?): List<QueryParameter> =
        listOfNotNull(versionId?.let { found -> QueryParameter(name = Headers.VERSION_ID, value = found.value) })

    private companion object {
        private val validity: ClosedRange<Duration> = 1.seconds..7.days
    }
}

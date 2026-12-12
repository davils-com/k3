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

package com.davils.k3.client.lambda

import com.davils.k3.auth.request.Method
import com.davils.k3.client.ClientConfiguration
import com.davils.k3.client.internal.engine.Bodies
import com.davils.k3.client.internal.engine.Headers
import com.davils.k3.client.internal.execution.Executor
import com.davils.k3.client.internal.execution.Request
import com.davils.k3.client.internal.execution.Safety
import com.davils.k3.core.checksum.ChecksumAlgorithm
import com.davils.k3.core.endpoint.Endpoint
import com.davils.k3.core.failure.Failure
import com.davils.k3.core.model.ObjectKey
import com.davils.kore.core.outcome.Outcome

/**
 * The answers of S3 Object Lambda functions: a function that transforms objects hands its result to S3 through
 * [respond]. On AWS the answer goes to the endpoint the route of the event names; on any other endpoint to that
 * endpoint itself.
 *
 * Every function is safe to call from several coroutines at once.
 *
 * @since 1.0.0
 */
public class ObjectLambda internal constructor(
    private val executor: Executor,
    private val configuration: ClientConfiguration,
) {
    /**
     * Sends [response] to S3. The body carries a CRC32C checksum. The call is retried only when it provably never
     * reached S3.
     *
     * @param response the answer.
     * @return nothing, or the failure.
     * @since 1.0.0
     */
    public suspend fun respond(response: LambdaResponse): Outcome<Unit, Failure> {
        val endpoint = endpointOf(response.route)
        val token = response.token.reveal { characters -> String(characters) }
        val headers = Headers.metadata(response.metadata) +
            Bodies.checksumOf(response.body, ChecksumAlgorithm.Crc32c) +
            Headers.optional(
                "x-amz-request-route" to response.route,
                "x-amz-request-token" to token,
                "x-amz-fwd-status" to response.status.toString(),
                "x-amz-fwd-error-code" to response.errorCode,
                "x-amz-fwd-error-message" to response.errorMessage,
                "x-amz-fwd-header-Content-Type" to response.body.mediaType?.toString(),
            )
        val request = Request(
            operation = OPERATION,
            method = Method.Post,
            safety = Safety.Unsafe,
            key = ObjectKey.parse(OPERATION),
            headers = headers,
            content = Bodies.contentOf(response.body, ChecksumAlgorithm.Crc32c),
            endpoint = endpoint,
            service = SERVICE,
        )
        return executor.run(request) { Outcome.Success(Unit) }
    }

    override fun toString(): String = "ObjectLambda(${configuration.endpoint})"

    private fun endpointOf(route: String): Endpoint {
        if (!configuration.endpoint.isAws) return configuration.endpoint
        return Endpoint.parse("https://$route.$SERVICE.${configuration.region.value}.amazonaws.com")
    }

    private companion object {
        private const val OPERATION: String = "WriteGetObjectResponse"
        private const val SERVICE: String = "s3-object-lambda"
    }
}

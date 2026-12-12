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

package com.davils.k3.client.internal.execution

import com.davils.k3.auth.credentials.Credentials
import com.davils.k3.auth.request.HttpRequest
import com.davils.k3.auth.signing.Payload
import com.davils.k3.auth.signing.PresignedRequest
import com.davils.k3.auth.signing.SigV4
import com.davils.k3.auth.signing.SignedRequest
import com.davils.k3.client.ClientConfiguration
import com.davils.k3.client.internal.directory.Directories
import com.davils.k3.core.checksum.ChecksumAlgorithm
import com.davils.k3.core.endpoint.Addressing
import kotlin.time.Duration

private const val AMAZON_PREFIX: String = "x-amz-"
private const val CONTENT_MD5: String = "content-md5"
private const val DECODED_LENGTH: String = "x-amz-decoded-content-length"
private const val TRAILER: String = "x-amz-trailer"

internal class Signing(private val configuration: ClientConfiguration, private val corrections: Corrections) {
    suspend fun sign(request: Request, credentials: Credentials): SignedRequest {
        val route = routeOf(request)
        val target = route.endpoint.target(bucket = route.bucket, key = request.key, addressing = route.addressing)
        val headers = request.headers.filterKeys(::isSigned) + streamingHeadersOf(request.content)
        val http = HttpRequest(method = request.method, target = target, query = request.query, headers = headers)
        return SigV4(route.region, Directories.serviceOf(request)).sign(
            request = http,
            credentials = credentials,
            at = corrections.now(),
            payload = payloadOf(request.content),
        )
    }

    suspend fun presign(request: Request, credentials: Credentials, expiresIn: Duration): PresignedRequest {
        val route = routeOf(request)
        val target = route.endpoint.target(bucket = route.bucket, key = request.key, addressing = route.addressing)
        val http = HttpRequest(
            method = request.method,
            target = target,
            query = request.query,
            headers = request.headers,
        )
        val signer = SigV4(route.region, Directories.serviceOf(request))
        return signer.presign(request = http, credentials = credentials, at = corrections.now(), expiresIn = expiresIn)
    }

    private fun routeOf(request: Request): Route {
        val explicit = request.endpoint?.let { endpoint ->
            Route(endpoint = endpoint, bucket = null, addressing = Addressing.PathStyle, region = configuration.region)
        }
        return explicit ?: Directories.routeOf(request, configuration) ?: regularOf(request)
    }

    private fun regularOf(request: Request): Route {
        val region = corrections.regionOf(request.bucket)
        return Route(
            endpoint = corrections.endpointOf(region),
            bucket = request.bucket,
            addressing = configuration.addressing,
            region = region,
        )
    }

    fun unsignedOf(request: Request): Map<String, String> = request.headers.filterKeys { name -> !isSigned(name) }

    private fun payloadOf(content: Content): Payload = when (content) {
        Content.Empty -> Payload.Hashed.Empty
        is Content.Bytes -> Payload.Hashed.of(content.bytes)
        is Content.Stream -> Payload.StreamingWithTrailer
    }

    private fun streamingHeadersOf(content: Content): Map<String, String> {
        val stream = content as? Content.Stream ?: return emptyMap()
        return mapOf(DECODED_LENGTH to stream.length.toString(), TRAILER to headerOf(stream.checksum))
    }

    private fun headerOf(algorithm: ChecksumAlgorithm): String = algorithm.header

    companion object {
        fun isSigned(name: String): Boolean {
            val lowered = name.lowercase()
            return lowered.startsWith(AMAZON_PREFIX) || lowered == CONTENT_MD5
        }
    }
}

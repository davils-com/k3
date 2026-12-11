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

package com.davils.k3.auth.signing

import com.davils.k3.auth.credentials.Credentials
import com.davils.k3.auth.request.HttpRequest
import com.davils.k3.auth.signing.internal.CanonicalRequest
import com.davils.k3.auth.signing.internal.Essentials
import com.davils.k3.auth.signing.internal.Primitives
import com.davils.k3.auth.signing.internal.SigV4aKeys
import com.davils.k3.auth.signing.internal.Timestamps
import com.davils.kore.core.annotation.DavilsInternal
import com.davils.kore.core.collection.immutableList
import com.davils.krypt.core.encoding.Hex
import kotlinx.io.bytestring.encodeToByteString
import kotlin.time.Instant

private const val ALGORITHM: String = "AWS4-ECDSA-P256-SHA256"
private const val DEFAULT_SERVICE: String = "s3"
private const val REGION_SET: String = "x-amz-region-set"
private const val EVERY_REGION: String = "*"

/**
 * AWS Signature Version 4A: ECDSA over P-256 with a key derived from the credentials, valid in every region of
 * [regionSet], as Multi-Region Access Points need it.
 *
 * @param regionSet the regions a signature is valid in, every region by default.
 * @property service the service the signatures are scoped to, `s3` by default.
 * @since 1.0.0
 */
public class SigV4a(regionSet: List<String> = listOf(EVERY_REGION), public val service: String = DEFAULT_SERVICE) {
    /**
     * The regions a signature is valid in; `*` for every region.
     *
     * @since 1.0.0
     */
    public val regionSet: List<String> = regionSet.immutableList()

    init {
        require(regionSet.isNotEmpty() && regionSet.none(String::isBlank)) { "A region set names at least one region" }
        require(service.isNotBlank() && service.none(Char::isWhitespace)) { "A service is a name without whitespace" }
    }

    /**
     * Signs [request] in its headers.
     *
     * @param request the request.
     * @param credentials the credentials.
     * @param at the moment of signing.
     * @param payload how the body is signed; streaming bodies are not signed in chunks under version 4A.
     * @return the signed request, never with a chunk signer.
     * @since 1.0.0
     */
    public suspend fun sign(
        request: HttpRequest,
        credentials: Credentials,
        at: Instant,
        payload: Payload = Payload.Unsigned,
    ): SignedRequest {
        val timestamp = Timestamps.of(at)
        val scope = "${Timestamps.dateOf(timestamp)}/$service/${Essentials.TERMINATOR}"
        val essentials = Essentials.of(
            request = request,
            credentials = credentials,
            timestamp = timestamp,
            payloadHash = payload.hash,
        )
        val prepared = request.withHeaders(essentials + mapOf(REGION_SET to regionSet.joinToString(separator = ",")))
        val canonical = CanonicalRequest(prepared, payload.hash)
        val parts = listOf(ALGORITHM, timestamp, scope, Primitives.sha256Hex(canonical.text))
        val text = parts.joinToString(separator = "\n")
        val key = SigV4aKeys.privateKeyOf(credentials)
        val signature = try {
            Hex.encode(Primitives.signEcdsa(key, text.encodeToByteString()))
        } finally {
            key.destroy()
        }
        val authorization = "$ALGORITHM Credential=${credentials.accessKeyId}/$scope, " +
            "SignedHeaders=${canonical.signedHeaders}, Signature=$signature"
        val signed = prepared.withHeaders(mapOf(Essentials.AUTHORIZATION to authorization))
        return SignedRequest(request = signed, signature = signature, chunks = null)
    }

    override fun toString(): String = "SigV4a(regionSet=$regionSet, service=$service)"
}

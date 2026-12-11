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

package com.davils.k3.auth.signing

import com.davils.k3.auth.credentials.Credentials
import com.davils.k3.auth.post.PostForm
import com.davils.k3.auth.post.PostPolicy
import com.davils.k3.auth.post.internal.PolicyDocument
import com.davils.k3.auth.request.HttpRequest
import com.davils.k3.auth.request.QueryParameter
import com.davils.k3.auth.signing.internal.CanonicalRequest
import com.davils.k3.auth.signing.internal.Essentials
import com.davils.k3.auth.signing.internal.Primitives
import com.davils.k3.auth.signing.internal.SigningKeys
import com.davils.k3.auth.signing.internal.Timestamps
import com.davils.k3.core.endpoint.Target
import com.davils.k3.core.model.Region
import com.davils.krypt.core.SecretBytes
import com.davils.krypt.core.encoding.Base64
import com.davils.krypt.core.encoding.Hex
import kotlin.time.Duration
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

private const val ALGORITHM: String = "AWS4-HMAC-SHA256"
private const val DEFAULT_SERVICE: String = "s3"
private val longestPresigning: Duration = 7.days

/**
 * AWS Signature Version 4 for one region: signs requests, presigns URLs and signs the policies of browser uploads.
 * Every signature derives its key anew from the credentials and destroys it afterwards, except the key a
 * [ChunkSigner] keeps until it finishes.
 *
 * @property region the region the signatures are scoped to.
 * @property service the service the signatures are scoped to, `s3` by default.
 * @since 1.0.0
 */
public class SigV4(public val region: Region, public val service: String = DEFAULT_SERVICE) {
    init {
        require(service.isNotBlank() && service.none(Char::isWhitespace)) { "A service is a name without whitespace" }
    }

    /**
     * Signs [request] in its headers.
     *
     * @param request the request.
     * @param credentials the credentials.
     * @param at the moment of signing, which S3 accepts within 15 minutes of its own clock.
     * @param payload how the body is signed.
     * @return the signed request, with a [ChunkSigner] for [Payload.Streaming] and [Payload.StreamingWithTrailer].
     * @since 1.0.0
     */
    public suspend fun sign(
        request: HttpRequest,
        credentials: Credentials,
        at: Instant,
        payload: Payload = Payload.Unsigned,
    ): SignedRequest {
        val timestamp = Timestamps.of(at)
        val scope = scopeOf(timestamp)
        val essentials = Essentials.of(
            request = request,
            credentials = credentials,
            timestamp = timestamp,
            payloadHash = payload.hash,
        )
        val prepared = request.withHeaders(essentials)
        val canonical = CanonicalRequest(prepared, payload.hash)
        val key = keyOf(credentials, timestamp)
        val signature = signatureOf(key = key, timestamp = timestamp, scope = scope, canonical = canonical.text)
        val authorization = "$ALGORITHM Credential=${credentials.accessKeyId}/$scope, " +
            "SignedHeaders=${canonical.signedHeaders}, Signature=$signature"
        val signed = prepared.withHeaders(mapOf(Essentials.AUTHORIZATION to authorization))
        val isChunked = payload == Payload.Streaming || payload == Payload.StreamingWithTrailer
        val chunks = ChunkSigner(key = key, scope = scope, timestamp = timestamp, seed = signature).takeIf { isChunked }
        chunks ?: key.destroy()
        return SignedRequest(request = signed, signature = signature, chunks = chunks)
    }

    /**
     * Presigns [request] in its query, so that anyone holding the URL can send it until it expires.
     *
     * @param request the request; its headers are signed and must be sent with it.
     * @param credentials the credentials.
     * @param at the moment of signing.
     * @param expiresIn how long the URL stays valid, from 1 second to 7 days.
     * @return the presigned request.
     * @throws IllegalArgumentException if [expiresIn] is outside 1 second to 7 days.
     * @since 1.0.0
     */
    public suspend fun presign(
        request: HttpRequest,
        credentials: Credentials,
        at: Instant,
        expiresIn: Duration,
    ): PresignedRequest {
        require(expiresIn in 1.seconds..longestPresigning) { "A presigned request lasts 1 second to 7 days" }
        val timestamp = Timestamps.of(at)
        val scope = scopeOf(timestamp)
        val hosted = request.withHeaders(mapOf(Essentials.HOST to request.target.authority))
        val signedHeaders = CanonicalRequest(hosted, Payload.Unsigned.hash).signedHeaders
        val session = Essentials.tokenOf(credentials).values
        val token = session.map { value -> QueryParameter(name = SESSION_PARAMETER, value = value) }
        val parameters = listOf(
            QueryParameter(name = "X-Amz-Algorithm", value = ALGORITHM),
            QueryParameter(name = "X-Amz-Credential", value = "${credentials.accessKeyId}/$scope"),
            QueryParameter(name = "X-Amz-Date", value = timestamp),
            QueryParameter(name = "X-Amz-Expires", value = expiresIn.inWholeSeconds.toString()),
            QueryParameter(name = "X-Amz-SignedHeaders", value = signedHeaders),
        )
        val prepared = hosted.withQuery(parameters + token)
        val canonical = CanonicalRequest(prepared, Payload.Unsigned.hash)
        val signature = keyOf(credentials, timestamp).use { key ->
            signatureOf(key = key, timestamp = timestamp, scope = scope, canonical = canonical.text)
        }
        val signed = prepared.withQuery(listOf(QueryParameter(name = "X-Amz-Signature", value = signature)))
        return PresignedRequest(
            method = request.method,
            url = signed.url,
            headers = request.headers - Essentials.HOST,
            expiresAt = at + expiresIn,
        )
    }

    /**
     * Signs [policy] for a browser upload by HTML form to [target].
     *
     * @param policy the policy.
     * @param credentials the credentials.
     * @param at the moment of signing.
     * @param target the bucket the form posts to.
     * @return the URL and the fields of the form.
     * @since 1.0.0
     */
    public suspend fun signPost(policy: PostPolicy, credentials: Credentials, at: Instant, target: Target): PostForm {
        val timestamp = Timestamps.of(at)
        val signing = mapOf(
            "x-amz-algorithm" to ALGORITHM,
            "x-amz-credential" to "${credentials.accessKeyId}/${scopeOf(timestamp)}",
            Essentials.DATE to timestamp,
        )
        val authentication = signing + Essentials.tokenOf(credentials)
        val encoded = Base64.encode(PolicyDocument.of(policy, authentication).encodeToByteArray())
        val signature = keyOf(credentials, timestamp).use { key -> Hex.encode(SigningKeys.sign(key, encoded)) }
        val fields = policy.fields + authentication + mapOf("policy" to encoded, "x-amz-signature" to signature)
        return PostForm(url = target.url(), fields = fields)
    }

    override fun toString(): String = "SigV4(region=$region, service=$service)"

    private fun scopeOf(timestamp: String): String =
        "${Timestamps.dateOf(timestamp)}/${region.value}/$service/${Essentials.TERMINATOR}"

    private suspend fun keyOf(credentials: Credentials, timestamp: String): SecretBytes = SigningKeys.of(
        secret = credentials.secretAccessKey,
        date = Timestamps.dateOf(timestamp),
        region = region.value,
        service = service,
    )

    private suspend fun signatureOf(key: SecretBytes, timestamp: String, scope: String, canonical: String): String {
        val text = listOf(ALGORITHM, timestamp, scope, Primitives.sha256Hex(canonical)).joinToString(separator = "\n")
        return Hex.encode(SigningKeys.sign(key, text))
    }

    private companion object {
        private const val SESSION_PARAMETER: String = "X-Amz-Security-Token"
    }
}

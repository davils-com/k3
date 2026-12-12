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

package com.davils.k3.client.internal.credentials

import com.davils.k3.auth.credentials.Credentials
import com.davils.k3.auth.credentials.CredentialsProvider
import com.davils.k3.auth.request.HttpRequest
import com.davils.k3.auth.request.Method
import com.davils.k3.auth.signing.Payload
import com.davils.k3.auth.signing.SigV4
import com.davils.k3.client.credentials.RoleConfiguration
import com.davils.k3.client.credentials.RoleIdentity
import com.davils.k3.client.credentials.TokenSource
import com.davils.k3.client.internal.execution.Answer
import com.davils.k3.core.endpoint.Endpoint
import com.davils.k3.core.failure.Failure
import com.davils.kapi.runtime.client.call.Call
import com.davils.kapi.runtime.client.call.apiCall
import com.davils.kapi.runtime.core.negotiation.MediaType
import com.davils.kore.core.outcome.Outcome
import com.davils.kore.core.outcome.flatMap
import kotlinx.io.bytestring.ByteString
import kotlinx.io.bytestring.encodeToByteString

private const val VERSION: String = "2011-06-15"
private const val SERVICE: String = "sts"
private const val ASSUME: String = "AssumeRole"
private const val WEB_IDENTITY: String = "AssumeRoleWithWebIdentity"
private const val HOST: String = "host"
private const val CONTENT_TYPE: String = "content-type"
private const val UNUSABLE: String = "STS issued no usable credentials"

internal class RoleProvider(
    private val configuration: RoleConfiguration,
    private val transport: CredentialsTransport,
) : CredentialsProvider {
    private val endpoint: Endpoint = configuration.endpoint

    private val roleArn: String = checkNotNull(configuration.roleArn)

    private val mediaType: MediaType = checkNotNull(MediaType.parseOrNull(Forms.MEDIA_TYPE))

    override suspend fun resolve(): Outcome<Credentials, Failure.Credentials> =
        when (val identity = checkNotNull(configuration.identity)) {
            is RoleIdentity.Credentials -> identity.provider.resolve().flatMap { credentials -> assumed(credentials) }
            is RoleIdentity.WebIdentity -> exchanged(identity.source)
        }

    override fun toString(): String = "RoleProvider($roleArn)"

    private suspend fun assumed(credentials: Credentials): Outcome<Credentials, Failure.Credentials> {
        val bytes = Forms.encode(fieldsOf(ASSUME)).encodeToByteString()
        val unsigned = HttpRequest(
            method = Method.Post,
            target = endpoint.target(),
            headers = mapOf(CONTENT_TYPE to Forms.MEDIA_TYPE),
        )
        val signed = SigV4(configuration.region, SERVICE).sign(
            request = unsigned,
            credentials = credentials,
            at = configuration.clock.now(),
            payload = Payload.Hashed.of(bytes),
        )
        val call = callOf(operation = ASSUME, url = signed.request.url, headers = signed.request.headers, bytes = bytes)
        return transport.exchange(call).flatMap { answer ->
            credentialsOf(answer, ASSUME)
        }
    }

    private suspend fun exchanged(source: TokenSource): Outcome<Credentials, Failure.Credentials> =
        source.token().flatMap { token ->
            val text = token.reveal { characters -> String(characters) }
            token.destroy()
            val bytes = Forms.encode(fieldsOf(WEB_IDENTITY) + ("WebIdentityToken" to text)).encodeToByteString()
            val call = callOf(
                operation = WEB_IDENTITY,
                url = endpoint.target().url(),
                headers = emptyMap(),
                bytes = bytes,
            )
            transport.exchange(call).flatMap { answer ->
                credentialsOf(answer, WEB_IDENTITY)
            }
        }

    private fun fieldsOf(action: String): List<Pair<String, String>> = listOfNotNull(
        "Action" to action,
        "Version" to VERSION,
        "RoleArn" to roleArn,
        "RoleSessionName" to configuration.sessionName,
        "DurationSeconds" to configuration.duration.inWholeSeconds.toString(),
        configuration.externalId?.let { id -> "ExternalId" to id }.takeIf { action == ASSUME },
    )

    private fun callOf(operation: String, url: String, headers: Map<String, String>, bytes: ByteString): Call =
        apiCall(operation = operation, method = Method.Post.wireName) {
            destination(url)
            headers.forEach { (name, value) -> if (name != HOST && name != CONTENT_TYPE) header(name, value) }
            body(mediaType, bytes)
        }

    private fun credentialsOf(answer: Answer, action: String): Outcome<Credentials, Failure.Credentials> {
        val credentials = RoleDocuments.credentialsOf(answer.content, action)
        return credentials?.let { found -> Outcome.Success(found) } ?: Outcome.Failure(Failure.Credentials(UNUSABLE))
    }
}

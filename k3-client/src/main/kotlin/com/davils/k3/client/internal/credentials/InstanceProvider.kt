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
import com.davils.k3.client.credentials.InstanceConfiguration
import com.davils.k3.core.failure.Failure
import com.davils.kapi.runtime.client.call.apiCall
import com.davils.kore.core.outcome.Outcome
import com.davils.kore.core.outcome.flatMap
import com.davils.krypt.core.SecretText
import kotlinx.io.bytestring.decodeToString

private const val SESSION_PATH: String = "/latest/api/token"
private const val ROLES_PATH: String = "/latest/meta-data/iam/security-credentials/"
private const val TTL_HEADER: String = "x-aws-ec2-metadata-token-ttl-seconds"
private const val SESSION_HEADER: String = "x-aws-ec2-metadata-token"
private const val SOURCE: String = "the instance metadata service"
private const val NO_ROLE: String = "$SOURCE names no role"
private const val NO_TOKEN: String = "$SOURCE issued no token"
private const val SLASH: Char = '/'
private val rolePattern: Regex = Regex("[\\w+=,.@-]{1,64}")

internal class InstanceProvider(
    private val configuration: InstanceConfiguration,
    private val transport: CredentialsTransport,
) : CredentialsProvider {
    private val base: String = configuration.endpoint.toString().trimEnd(SLASH)

    override suspend fun resolve(): Outcome<Credentials, Failure.Credentials> = token().flatMap { token ->
        val credentials = role(token).flatMap { role -> served(token, role) }
        token.destroy()
        credentials
    }

    private suspend fun token(): Outcome<SecretText, Failure.Credentials> {
        val lifetime = configuration.tokenLifetime.inWholeSeconds.toString()
        val call = apiCall(operation = "GetMetadataToken", method = "PUT") {
            destination(base + SESSION_PATH)
            header(name = TTL_HEADER, value = lifetime)
        }
        return transport.exchange(call).flatMap { answer ->
            val text = answer.content.decodeToString().trim()
            val token = text.takeIf(String::isNotEmpty)?.let(SecretText::of)
            token?.let { found -> Outcome.Success(found) } ?: Outcome.Failure(Failure.Credentials(NO_TOKEN))
        }
    }

    private suspend fun role(token: SecretText): Outcome<String, Failure.Credentials> =
        read(token, ROLES_PATH).flatMap { text ->
            val role = text.lines().firstNotNullOfOrNull { line -> line.trim().takeIf(rolePattern::matches) }
            role?.let { found -> Outcome.Success(found) } ?: Outcome.Failure(Failure.Credentials(NO_ROLE))
        }

    private suspend fun served(token: SecretText, role: String): Outcome<Credentials, Failure.Credentials> =
        read(token, ROLES_PATH + role).flatMap { text -> ServedDocuments.credentialsOf(text = text, source = SOURCE) }

    private suspend fun read(token: SecretText, path: String): Outcome<String, Failure.Credentials> {
        val value = token.reveal { characters -> String(characters) }
        val call = apiCall(operation = "GetMetadata", method = "GET") {
            destination(base + path)
            header(name = SESSION_HEADER, value = value)
        }
        return transport.exchange(call).flatMap { answer -> Outcome.Success(answer.content.decodeToString()) }
    }
}

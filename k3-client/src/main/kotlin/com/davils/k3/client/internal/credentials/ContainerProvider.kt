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
import com.davils.k3.client.credentials.ContainerConfiguration
import com.davils.k3.core.failure.Failure
import com.davils.kapi.runtime.client.call.apiCall
import com.davils.kore.core.outcome.Outcome
import com.davils.kore.core.outcome.flatMap
import kotlinx.io.bytestring.decodeToString

private const val SOURCE: String = "the container credentials endpoint"
private const val UNSET: String =
    "neither AWS_CONTAINER_CREDENTIALS_RELATIVE_URI nor a trusted AWS_CONTAINER_CREDENTIALS_FULL_URI is set"

internal class ContainerProvider(
    private val configuration: ContainerConfiguration,
    private val target: ContainerTarget?,
    private val transport: CredentialsTransport,
) : CredentialsProvider {
    override suspend fun resolve(): Outcome<Credentials, Failure.Credentials> {
        val url = target?.url ?: return Outcome.Failure(Failure.Credentials(UNSET))
        return authorization().flatMap { authorization ->
            val call = apiCall(operation = "GetContainerCredentials", method = "GET") {
                destination(url)
                authorization?.let { value -> header(name = AUTHORIZATION, value = value) }
            }
            transport.exchange(call).flatMap { answer ->
                ServedDocuments.credentialsOf(text = answer.content.decodeToString(), source = SOURCE)
            }
        }
    }

    override fun toString(): String = "ContainerProvider(${target?.endpoint ?: NONE})"

    private suspend fun authorization(): Outcome<String?, Failure.Credentials> {
        val source = configuration.authorization
            ?: return Outcome.Success(ContainerTarget.authorizationOf(configuration.environment))
        return source.token().flatMap { token ->
            val text = token.reveal { characters -> String(characters) }
            token.destroy()
            Outcome.Success(text)
        }
    }

    private companion object {
        private const val AUTHORIZATION: String = "Authorization"
        private const val NONE: String = "none"
    }
}

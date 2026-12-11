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

package com.davils.k3.auth.credentials.internal

import com.davils.k3.auth.credentials.Credentials
import com.davils.k3.auth.credentials.CredentialsProvider
import com.davils.k3.core.failure.Failure
import com.davils.knot.environment.Environment
import com.davils.kore.core.outcome.Outcome
import com.davils.krypt.core.SecretText

private const val ACCESS_VARIABLE: String = "AWS_ACCESS_KEY_ID"
private const val KEY_VARIABLE: String = "AWS_SECRET_ACCESS_KEY"
private const val SESSION_VARIABLE: String = "AWS_SESSION_TOKEN"

internal class EnvironmentProvider(private val environment: Environment) : CredentialsProvider {
    override suspend fun resolve(): Outcome<Credentials, Failure.Credentials> {
        val accessKey = valueOf(ACCESS_VARIABLE)
        val secretKey = valueOf(KEY_VARIABLE)?.let(SecretText::of)
        val token = valueOf(SESSION_VARIABLE)?.let(SecretText::of)
        val credentials = secretKey?.let { secret ->
            credentialsOf(accessKey = accessKey, secret = secret, token = token)
        }
        secretKey?.destroy()
        token?.destroy()
        val reason = "$ACCESS_VARIABLE and $KEY_VARIABLE are not both set to valid values"
        return credentials?.let { present -> Outcome.Success(present) } ?: Outcome.Failure(Failure.Credentials(reason))
    }

    private fun credentialsOf(accessKey: String?, secret: SecretText, token: SecretText?): Credentials? {
        val key = accessKey ?: return null
        return Credentials.ofOrNull(accessKeyId = key, secretAccessKey = secret, sessionToken = token)
    }

    private fun valueOf(name: String): String? = environment.variable(name)?.takeIf(String::isNotBlank)
}

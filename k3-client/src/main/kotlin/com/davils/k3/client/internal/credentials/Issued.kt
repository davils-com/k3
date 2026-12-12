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
import com.davils.krypt.core.SecretText
import kotlin.time.Instant

internal object Issued {
    fun credentialsOf(
        accessKeyId: String?,
        secretAccessKey: String?,
        token: String?,
        expiration: String?,
    ): Credentials? {
        val key = accessKeyId ?: return null
        val secret = secretAccessKey?.let(SecretText::of)
        val session = token?.let(SecretText::of)
        val expires = expiration?.let { text -> runCatching { Instant.parse(text) }.getOrNull() }
        val credentials = secret?.let { found ->
            Credentials.ofOrNull(
                accessKeyId = key,
                secretAccessKey = found,
                sessionToken = session,
                expiration = expires,
            )
        }
        secret?.destroy()
        session?.destroy()
        return credentials
    }
}

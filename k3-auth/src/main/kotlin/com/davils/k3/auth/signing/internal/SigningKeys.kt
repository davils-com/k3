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

package com.davils.k3.auth.signing.internal

import com.davils.krypt.core.SecretBytes
import com.davils.krypt.core.SecretText
import kotlinx.io.bytestring.ByteString
import kotlinx.io.bytestring.encodeToByteString

private const val PREFIX: String = "AWS4"

internal object SigningKeys {
    suspend fun of(secret: SecretText, date: String, region: String, service: String): SecretBytes {
        val seed = prefixed(PREFIX, secret)
        val dated = step(seed, date)
        val regional = step(dated, region)
        val scoped = step(regional, service)
        return step(scoped, Essentials.TERMINATOR)
    }

    suspend fun sign(key: SecretBytes, text: String): ByteString = Primitives.hmac(key, text.encodeToByteString())

    fun prefixed(prefix: String, secret: SecretText): SecretBytes = secret.utf8().use { utf8 ->
        utf8.reveal { bytes -> SecretBytes.adopt(prefix.encodeToByteArray() + bytes) }
    }

    private suspend fun step(key: SecretBytes, text: String): SecretBytes =
        key.use { present -> SecretBytes.adopt(sign(present, text).toByteArray()) }
}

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

package com.davils.k3.auth.signing.internal

import com.davils.kore.core.annotation.DavilsInternal
import com.davils.kore.core.outcome.getOrElse
import com.davils.krypt.core.SecretBytes
import com.davils.krypt.core.algorithm.DigestAlgorithm
import com.davils.krypt.core.algorithm.MacAlgorithm
import com.davils.krypt.core.algorithm.SignatureAlgorithm
import com.davils.krypt.core.encoding.Hex
import com.davils.krypt.primitive.Crypto
import com.davils.krypt.primitive.key.PrivateKey
import com.davils.krypt.primitive.key.SecretKey
import com.davils.krypt.primitive.signature.SignatureFormat
import kotlinx.io.bytestring.ByteString
import kotlinx.io.bytestring.encodeToByteString

internal object Primitives {
    private val crypto: Crypto = Crypto()

    fun sha256(bytes: ByteString): ByteString {
        val found = crypto.digests.digester(DigestAlgorithm.Sha256)
        val digester = checkNotNull(found) { "The JVM hashes SHA-256 incrementally" }
        digester.update(bytes)
        return digester.finish()
    }

    fun sha256Hex(bytes: ByteString): String = Hex.encode(sha256(bytes))

    fun sha256Hex(text: String): String = sha256Hex(text.encodeToByteString())

    suspend fun hmac(key: SecretBytes, data: ByteString): ByteString {
        val padded = key.reveal { bytes ->
            val length = maxOf(a = bytes.size, b = SecretKey.MINIMUM_BYTES)
            SecretBytes.adopt(bytes.copyOf(length))
        }
        val secret = padded.use(SecretKey::of)
        return try {
            crypto.macs.mac(key = secret, data = data, algorithm = MacAlgorithm.HmacSha256)
        } finally {
            secret.destroy()
        }
    }

    suspend fun privateKey(pkcs8: SecretBytes): PrivateKey {
        val decoded = crypto.keys.decodePrivate(pkcs8)
        return decoded.getOrElse { failure -> error("A derived key is no private key: $failure") }
    }

    suspend fun signEcdsa(key: PrivateKey, data: ByteString): ByteString = crypto.signatures.sign(
        key = key,
        data = data,
        algorithm = SignatureAlgorithm.EcdsaSha256,
        format = SignatureFormat.Der,
    )
}

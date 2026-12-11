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

import com.davils.k3.auth.credentials.Credentials
import com.davils.krypt.core.SecretBytes
import com.davils.krypt.primitive.key.PrivateKey
import kotlinx.io.bytestring.ByteString
import java.math.BigInteger
import java.nio.ByteBuffer

private const val PREFIX: String = "AWS4A"
private const val LABEL: String = "AWS4-ECDSA-P256-SHA256"
private const val ORDER_MINUS_TWO: String = "FFFFFFFF00000000FFFFFFFFFFFFFFFFBCE6FAADA7179E84F3B9CAC2FC63254F"
private const val HEX_RADIX: Int = 16
private const val POSITIVE: Int = 1
private const val LAST_COUNTER: Int = 254
private const val KEY_BITS: Int = 256
private const val FIXED_BYTES: Int = 10
private const val SCALAR_BYTES: Int = 32

private val pkcs8Prefix: ByteArray = byteArrayOf(
    0x30, 0x41, 0x02, 0x01, 0x00, 0x30, 0x13, 0x06, 0x07, 0x2a, 0x86.toByte(), 0x48, 0xce.toByte(), 0x3d, 0x02, 0x01,
    0x06, 0x08, 0x2a, 0x86.toByte(), 0x48, 0xce.toByte(), 0x3d, 0x03, 0x01, 0x07, 0x04, 0x27, 0x30, 0x25, 0x02, 0x01,
    0x01, 0x04, 0x20,
)

internal object SigV4aKeys {
    val limit: BigInteger = BigInteger(ORDER_MINUS_TWO, HEX_RADIX)

    suspend fun privateKeyOf(credentials: Credentials): PrivateKey {
        val pkcs8 = scalarOf(credentials).use { scalar ->
            scalar.reveal { bytes -> SecretBytes.adopt(pkcs8Prefix + bytes) }
        }
        return pkcs8.use { encoded -> Primitives.privateKey(encoded) }
    }

    suspend fun scalarOf(credentials: Credentials, limit: BigInteger = this.limit): SecretBytes {
        val key = SigningKeys.prefixed(PREFIX, credentials.secretAccessKey)
        return key.use { secret ->
            var counter = 1
            var accepted: BigInteger? = null
            while (accepted == null && counter <= LAST_COUNTER) {
                val mac = Primitives.hmac(secret, fixedInput(credentials.accessKeyId, counter))
                accepted = BigInteger(POSITIVE, mac.toByteArray()).takeIf { candidate -> candidate <= limit }
                counter++
            }
            val candidate = checkNotNull(accepted) { "Some counter yields a candidate below the order" }
            val scalar = candidate.add(BigInteger.ONE)
            SecretBytes.adopt(fixedWidth(scalar.toByteArray()))
        }
    }

    private fun fixedWidth(bytes: ByteArray): ByteArray {
        val trimmed = bytes.takeLast(SCALAR_BYTES).toByteArray()
        return ByteArray(SCALAR_BYTES - trimmed.size) + trimmed
    }

    private fun fixedInput(accessKeyId: String, counter: Int): ByteString {
        val label = LABEL.encodeToByteArray()
        val key = accessKeyId.encodeToByteArray()
        val buffer = ByteBuffer.allocate(FIXED_BYTES + label.size + key.size)
        buffer.putInt(1)
        buffer.put(label)
        buffer.put(0)
        buffer.put(key)
        buffer.put(counter.toByte())
        buffer.putInt(KEY_BITS)
        return ByteString(buffer.array())
    }
}

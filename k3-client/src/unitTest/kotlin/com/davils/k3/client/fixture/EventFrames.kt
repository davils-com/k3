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

package com.davils.k3.client.fixture

import java.nio.ByteBuffer
import java.util.zip.CRC32

private const val PRELUDE: Int = 12
private const val TRAILER: Int = 4
private const val STRING: Byte = 7

internal object EventFrames {
    fun event(type: String, payload: ByteArray = ByteArray(0)): ByteArray =
        frame(mapOf(":message-type" to "event", ":event-type" to type), payload)

    fun error(code: String, message: String): ByteArray =
        frame(mapOf(":message-type" to "error", ":error-code" to code, ":error-message" to message))

    fun frame(
        headers: Map<String, String>,
        payload: ByteArray = ByteArray(0),
        headerType: Byte = STRING,
        headersLength: Int? = null,
    ): ByteArray {
        val encoded = headers.entries.fold(ByteArray(0)) { bytes, (name, value) ->
            bytes + headerOf(name = name, value = value, type = headerType)
        }
        return sealed(headers = encoded, payload = payload, headersLength = headersLength ?: encoded.size)
    }

    fun sealed(headers: ByteArray, payload: ByteArray, headersLength: Int = headers.size): ByteArray {
        val total = PRELUDE + headers.size + payload.size + TRAILER
        val prelude = intOf(total) + intOf(headersLength)
        val head = prelude + intOf(crcOf(prelude))
        val body = head + headers + payload
        return body + intOf(crcOf(body))
    }

    private fun headerOf(name: String, value: String, type: Byte): ByteArray {
        val nameBytes = name.encodeToByteArray()
        val valueBytes = value.encodeToByteArray()
        val buffer = ByteBuffer.allocate(Short.SIZE_BYTES)
        buffer.putShort(valueBytes.size.toShort())
        val length = buffer.array()
        return byteArrayOf(nameBytes.size.toByte()) + nameBytes + byteArrayOf(type) + length + valueBytes
    }

    private fun crcOf(bytes: ByteArray): Int {
        val crc = CRC32()
        crc.update(bytes)
        return crc.value.toInt()
    }

    private fun intOf(value: Int): ByteArray {
        val buffer = ByteBuffer.allocate(Int.SIZE_BYTES)
        buffer.putInt(value)
        return buffer.array()
    }
}

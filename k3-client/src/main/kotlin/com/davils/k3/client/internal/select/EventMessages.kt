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

package com.davils.k3.client.internal.select

import com.davils.k3.core.failure.Failure
import com.davils.k3.core.failure.FailureException
import kotlinx.io.Buffer
import kotlinx.io.bytestring.ByteString
import kotlinx.io.readByteString
import kotlinx.io.readString
import kotlinx.io.write
import java.util.zip.CRC32

private const val PRELUDE: Int = 12
private const val PRELUDE_CHECKED: Int = 8
private const val TRAILER: Int = 4
private const val STRING: Byte = 7
private const val BYTE_MASK: Int = 0xFF
private const val SHORT_MASK: Int = 0xFFFF
private const val WORD_MASK: Long = 0xFFFFFFFFL
private const val MAX_HEADERS: Int = 64
private const val TYPE_AND_LENGTH: Int = 3
private const val CUT_SHORT: String = "an event header is longer than its message"

internal object EventMessages {
    const val SMALLEST: Int = PRELUDE + TRAILER

    const val LARGEST: Int = 16 * 1_024 * 1_024

    fun read(bytes: ByteString): EventMessage = bufferOf(bytes).use { source ->
        val total = source.readInt()
        val headersLength = source.readInt()
        val preludeCrc = source.readInt().toLong() and WORD_MASK
        val isPreludeWhole = crcOf(bytes, PRELUDE_CHECKED) == preludeCrc
        val isWhole = isPreludeWhole && crcOf(bytes, total - TRAILER) == trailerOf(bytes)
        if (!isWhole || headersLength !in 0..total - SMALLEST) throw malformed("an event message failed its checksum")
        val headers = headersOf(source.readByteString(headersLength))
        val payload = source.readByteString(total - SMALLEST - headersLength)
        EventMessage(headers, payload)
    }

    fun malformed(reason: String): FailureException = FailureException(Failure.Malformed(reason))

    private fun headersOf(bytes: ByteString): Map<String, String> = bufferOf(bytes).use { source ->
        val headers = mutableMapOf<String, String>()
        while (!source.exhausted()) {
            if (headers.size >= MAX_HEADERS) throw malformed("an event message has too many headers")
            val name = nameOf(source)
            headers[name] = valueOf(source)
        }
        headers
    }

    private fun nameOf(source: Buffer): String {
        val length = (source.readByte().toInt() and BYTE_MASK).toLong()
        if (source.size < length + TYPE_AND_LENGTH) throw malformed(CUT_SHORT)
        return source.readString(length)
    }

    private fun valueOf(source: Buffer): String {
        if (source.readByte() != STRING) throw malformed("an event header is no string")
        val length = (source.readShort().toInt() and SHORT_MASK).toLong()
        if (source.size < length) throw malformed(CUT_SHORT)
        return source.readString(length)
    }

    private fun trailerOf(bytes: ByteString): Long {
        val trailer = bytes.substring(startIndex = bytes.size - TRAILER, endIndex = bytes.size)
        return bufferOf(trailer).use { source -> source.readInt().toLong() and WORD_MASK }
    }

    private fun bufferOf(bytes: ByteString): Buffer {
        val buffer = Buffer()
        buffer.write(bytes)
        return buffer
    }

    private fun crcOf(bytes: ByteString, length: Int): Long {
        val crc = CRC32()
        crc.update(bytes.toByteArray(startIndex = 0, endIndex = length))
        return crc.value
    }
}

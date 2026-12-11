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

package com.davils.k3.auth.signing

import com.davils.k3.core.checksum.Checksum
import kotlinx.io.bytestring.ByteString
import kotlinx.io.bytestring.encodeToByteString

private const val CRLF: String = "\r\n"
private const val HEX_RADIX: Int = 16

/**
 * Frames the chunks of an `aws-chunked` body that is not signed, `STREAMING-UNSIGNED-PAYLOAD-TRAILER`.
 *
 * @since 1.0.0
 */
public object UnsignedChunks {
    /**
     * Frames one chunk of the body.
     *
     * @param data the chunk, not empty.
     * @return the framed chunk.
     * @throws IllegalArgumentException if [data] is empty, which only [finish] may send.
     * @since 1.0.0
     */
    public fun chunk(data: ByteString): ByteString {
        require(data.size > 0) { "Only the final chunk is empty" }
        val head = "${data.size.toString(HEX_RADIX)}$CRLF".encodeToByteArray()
        return ByteString(head + data.toByteArray() + CRLF.encodeToByteArray())
    }

    /**
     * Frames the final, empty chunk and the trailer.
     *
     * @param trailer the checksum sent as trailer, or `null` for none.
     * @return the framed final chunk with its trailer.
     * @since 1.0.0
     */
    public fun finish(trailer: Checksum? = null): ByteString {
        val present = trailer ?: return "0$CRLF$CRLF".encodeToByteString()
        return "0$CRLF${present.algorithm.header}:${present.value}$CRLF$CRLF".encodeToByteString()
    }
}

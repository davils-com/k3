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

import com.davils.k3.core.checksum.ChecksumAlgorithm

private const val HEX_RADIX: Int = 16
private const val CRLF: Long = 2
private const val SIGNATURE: Long = 64
private const val CHUNK_SIGNATURE: Long = 17
private const val TRAILER_SIGNATURE: Long = 24
private const val BASE64_GROUP: Int = 3
private const val BASE64_WIDTH: Int = 4

/**
 * The length of an `aws-chunked` body on the wire, which the `Content-Length` of the request carries while
 * `x-amz-decoded-content-length` carries the length of the data.
 *
 * @since 1.0.0
 */
public object ChunkedLength {
    /**
     * The length of a body framed by [ChunkSigner].
     *
     * @param decodedLength the length of the data.
     * @param chunkSize the size of every chunk but the last.
     * @param trailer the algorithm of the trailing checksum, or `null` for none.
     * @return the length on the wire.
     * @throws IllegalArgumentException if [decodedLength] is negative or [chunkSize] is not positive.
     * @since 1.0.0
     */
    public fun signed(decodedLength: Long, chunkSize: Int, trailer: ChecksumAlgorithm? = null): Long {
        val chunks = chunksOf(decodedLength, chunkSize) { size ->
            hexOf(size) + CHUNK_SIGNATURE + SIGNATURE + CRLF + size + CRLF
        }
        val last = 1 + CHUNK_SIGNATURE + SIGNATURE + CRLF
        val present = trailer ?: return chunks + last + CRLF
        return chunks + last + lineOf(present) + CRLF + TRAILER_SIGNATURE + SIGNATURE + CRLF + CRLF
    }

    /**
     * The length of a body framed by [UnsignedChunks].
     *
     * @param decodedLength the length of the data.
     * @param chunkSize the size of every chunk but the last.
     * @param trailer the algorithm of the trailing checksum, or `null` for none.
     * @return the length on the wire.
     * @throws IllegalArgumentException if [decodedLength] is negative or [chunkSize] is not positive.
     * @since 1.0.0
     */
    public fun unsigned(decodedLength: Long, chunkSize: Int, trailer: ChecksumAlgorithm? = null): Long {
        val chunks = chunksOf(decodedLength, chunkSize) { size -> hexOf(size) + CRLF + size + CRLF }
        val last = 1 + CRLF
        val present = trailer ?: return chunks + last + CRLF
        return chunks + last + lineOf(present) + CRLF + CRLF
    }

    private fun chunksOf(decodedLength: Long, chunkSize: Int, length: (Long) -> Long): Long {
        require(decodedLength >= 0 && chunkSize > 0) { "A chunked body has a length and chunks of at least one byte" }
        val full = decodedLength / chunkSize
        val rest = decodedLength % chunkSize
        val tail = length(rest).takeIf { rest > 0 } ?: 0
        return full * length(chunkSize.toLong()) + tail
    }

    private fun hexOf(size: Long): Long = size.toString(HEX_RADIX).length.toLong()

    private fun lineOf(algorithm: ChecksumAlgorithm): Long {
        val encoded = (algorithm.length + BASE64_GROUP - 1) / BASE64_GROUP * BASE64_WIDTH
        return algorithm.header.length + 1L + encoded
    }
}

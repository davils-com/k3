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

import com.davils.k3.auth.signing.internal.Essentials
import com.davils.k3.auth.signing.internal.Primitives
import com.davils.k3.auth.signing.internal.SigningKeys
import com.davils.k3.core.checksum.Checksum
import com.davils.krypt.core.SecretBytes
import com.davils.krypt.core.encoding.Hex
import kotlinx.io.bytestring.ByteString
import kotlinx.io.bytestring.encodeToByteString

private const val PAYLOAD: String = "AWS4-HMAC-SHA256-PAYLOAD"
private const val TRAILER: String = "AWS4-HMAC-SHA256-TRAILER"
private const val CRLF: String = "\r\n"
private const val HEX_RADIX: Int = 16

/**
 * Signs the chunks of an `aws-chunked` body in order, each signature chained to the one before it. A signer belongs to
 * one request and is not safe for concurrent use; [finish] ends it and destroys its key.
 *
 * @since 1.0.0
 */
public class ChunkSigner internal constructor(
    private val key: SecretBytes,
    private val scope: String,
    private val timestamp: String,
    seed: String,
) {
    private var previous: String = seed

    /**
     * Frames and signs one chunk of the body.
     *
     * @param data the chunk, not empty.
     * @return the framed chunk: its size, its signature, the data and the line ends.
     * @throws IllegalArgumentException if [data] is empty, which only [finish] may send.
     * @throws IllegalStateException if the signer has finished.
     * @since 1.0.0
     */
    public suspend fun chunk(data: ByteString): ByteString {
        require(data.size > 0) { "Only the final chunk is empty" }
        val signature = signed(PAYLOAD, Essentials.EMPTY_HASH, Primitives.sha256Hex(data))
        val head = "${data.size.toString(HEX_RADIX)};chunk-signature=$signature$CRLF".encodeToByteArray()
        return ByteString(head + data.toByteArray() + CRLF.encodeToByteArray())
    }

    /**
     * Signs the final, empty chunk and the trailer, and destroys the key of this signer.
     *
     * @param trailer the checksum sent as trailer, or `null` for none.
     * @return the framed final chunk with its trailer.
     * @throws IllegalStateException if the signer has finished.
     * @since 1.0.0
     */
    public suspend fun finish(trailer: Checksum? = null): ByteString {
        try {
            val signature = signed(PAYLOAD, Essentials.EMPTY_HASH, Essentials.EMPTY_HASH)
            val head = "0;chunk-signature=$signature$CRLF"
            val present = trailer ?: return (head + CRLF).encodeToByteString()
            return trailed(head, present)
        } finally {
            key.destroy()
        }
    }

    override fun toString(): String = "ChunkSigner($scope)"

    private suspend fun trailed(head: String, trailer: Checksum): ByteString {
        val line = "${trailer.algorithm.header}:${trailer.value}"
        val signature = signed(TRAILER, Primitives.sha256Hex(line + "\n"))
        return "$head$line${CRLF}x-amz-trailer-signature:$signature$CRLF$CRLF".encodeToByteString()
    }

    private suspend fun signed(algorithm: String, vararg hashes: String): String {
        check(!key.isDestroyed) { "The chunk signer has finished" }
        val text = (listOf(algorithm, timestamp, scope, previous) + hashes).joinToString(separator = "\n")
        previous = Hex.encode(SigningKeys.sign(key, text))
        return previous
    }
}

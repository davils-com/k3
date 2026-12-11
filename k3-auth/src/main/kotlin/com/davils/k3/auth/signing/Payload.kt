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
import kotlinx.io.bytestring.ByteString

private const val HEX_LENGTH: Int = 64
private const val HEX_DIGITS: String = "0123456789abcdef"

/**
 * How the body of a request is signed, as the header `x-amz-content-sha256` names it.
 *
 * @since 1.0.0
 */
public sealed interface Payload {
    /**
     * The value of `x-amz-content-sha256`.
     *
     * @since 1.0.0
     */
    public val hash: String

    /**
     * A body that is not signed, `UNSIGNED-PAYLOAD`; TLS and a checksum protect it instead.
     *
     * @since 1.0.0
     */
    public data object Unsigned : Payload {
        override val hash: String get() = "UNSIGNED-PAYLOAD"
    }

    /**
     * A body signed by its SHA-256.
     *
     * @property hash the SHA-256 of the body in lower case hex.
     * @since 1.0.0
     */
    public class Hashed private constructor(override val hash: String) : Payload {
        override fun equals(other: Any?): Boolean = other is Hashed && other.hash == hash

        override fun hashCode(): Int = hash.hashCode()

        override fun toString(): String = "Hashed($hash)"

        /**
         * Making of hashed payloads.
         *
         * @since 1.0.0
         */
        public companion object {
            /**
             * The payload of an empty body.
             *
             * @since 1.0.0
             */
            public val Empty: Hashed = Hashed(Essentials.EMPTY_HASH)

            /**
             * The payload of [bytes].
             *
             * @param bytes the body.
             * @return the payload.
             * @since 1.0.0
             */
            public fun of(bytes: ByteString): Hashed = Hashed(Primitives.sha256Hex(bytes))

            /**
             * Reads [hash] as the SHA-256 of a body.
             *
             * @param hash the hash.
             * @return the payload, or `null` if [hash] is not 64 lower case hex digits.
             * @since 1.0.0
             */
            public fun parseOrNull(hash: String): Hashed? =
                Hashed(hash).takeIf { hash.length == HEX_LENGTH && hash.all { digit -> digit in HEX_DIGITS } }
        }
    }

    /**
     * A body sent in chunks, each signed, `STREAMING-AWS4-HMAC-SHA256-PAYLOAD`.
     *
     * @since 1.0.0
     */
    public data object Streaming : Payload {
        override val hash: String get() = "STREAMING-AWS4-HMAC-SHA256-PAYLOAD"
    }

    /**
     * A body sent in signed chunks with a signed trailer, `STREAMING-AWS4-HMAC-SHA256-PAYLOAD-TRAILER`.
     *
     * @since 1.0.0
     */
    public data object StreamingWithTrailer : Payload {
        override val hash: String get() = "STREAMING-AWS4-HMAC-SHA256-PAYLOAD-TRAILER"
    }

    /**
     * A body sent in unsigned chunks with a trailer, `STREAMING-UNSIGNED-PAYLOAD-TRAILER`.
     *
     * @since 1.0.0
     */
    public data object UnsignedWithTrailer : Payload {
        override val hash: String get() = "STREAMING-UNSIGNED-PAYLOAD-TRAILER"
    }
}

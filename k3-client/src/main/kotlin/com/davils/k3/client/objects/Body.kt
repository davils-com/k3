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

package com.davils.k3.client.objects

import com.davils.k3.client.internal.Descriptions
import com.davils.kapi.runtime.core.negotiation.MediaType
import kotlinx.coroutines.flow.Flow
import kotlinx.io.bytestring.ByteString

/**
 * The content of an object to upload.
 *
 * @since 1.0.0
 */
public sealed interface Body {
    /**
     * The length of the content in bytes.
     *
     * @since 1.0.0
     */
    public val length: Long

    /**
     * The media type of the content, or `null` for `application/octet-stream`.
     *
     * @since 1.0.0
     */
    public val mediaType: MediaType?

    /**
     * Content held in memory. It is sent with a signed payload hash and may be retried.
     *
     * @property bytes the content.
     * @property mediaType the media type, or `null` for `application/octet-stream`.
     * @since 1.0.0
     */
    public class Bytes(public val bytes: ByteString, override val mediaType: MediaType? = null) : Body {
        override val length: Long get() = bytes.size.toLong()

        private val identity: List<Any?> get() = listOf(bytes, mediaType)

        override fun equals(other: Any?): Boolean = other is Bytes && other.identity == identity

        override fun hashCode(): Int = identity.hashCode()

        override fun toString(): String = Descriptions.describe(
            "Body.Bytes",
            "length" to length,
            "mediaType" to mediaType,
        )
    }

    /**
     * Content streamed as it is sent, signed chunk by chunk with a trailing checksum. The client asks [chunks] for a
     * fresh flow for every attempt, but sends a stream again only when it provably never reached the server.
     *
     * The flow must deliver exactly [length] bytes; otherwise the upload fails with `Failure.Refused` and S3 keeps
     * nothing. An exception the flow throws is rethrown to the caller.
     *
     * @property length the length of the content in bytes.
     * @property mediaType the media type, or `null` for `application/octet-stream`.
     * @property chunks makes the flow of the content, in pieces of any size.
     * @throws IllegalArgumentException if [length] is negative.
     * @since 1.0.0
     */
    public class Stream(
        override val length: Long,
        override val mediaType: MediaType? = null,
        public val chunks: () -> Flow<ByteString>,
    ) : Body {
        init {
            require(length >= 0) { "A stream has a length of zero or more bytes" }
        }

        private val identity: List<Any?> get() = listOf(length, mediaType, chunks)

        override fun equals(other: Any?): Boolean = other is Stream && other.identity == identity

        override fun hashCode(): Int = identity.hashCode()

        override fun toString(): String = Descriptions.describe(
            "Body.Stream",
            "length" to length,
            "mediaType" to mediaType,
        )
    }
}

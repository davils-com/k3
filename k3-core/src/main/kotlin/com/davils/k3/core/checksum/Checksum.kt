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

package com.davils.k3.core.checksum

import com.davils.kore.core.outcome.Outcome
import com.davils.krypt.core.encoding.Base64
import kotlinx.io.bytestring.ByteString

private const val PART_SEPARATOR: Char = '-'

/**
 * A checksum as the `x-amz-checksum-*` headers carry it: the Base64 of its bytes, followed by `-` and the number of
 * parts for a composite checksum.
 *
 * @property algorithm the algorithm.
 * @property value the checksum as S3 writes it.
 * @since 1.0.0
 */
public class Checksum internal constructor(public val algorithm: ChecksumAlgorithm, public val value: String) {
    /**
     * The number of parts of a composite checksum, or `null` for a checksum of the full object.
     *
     * @since 1.0.0
     */
    public val parts: Int? get() = value.substringAfterLast(PART_SEPARATOR, missingDelimiterValue = "").toIntOrNull()

    /**
     * Whether this checksum covers the whole object rather than the checksums of its parts.
     *
     * @since 1.0.0
     */
    public val isFullObject: Boolean get() = parts == null

    override fun equals(other: Any?): Boolean =
        other is Checksum && other.algorithm == algorithm && other.value == value

    override fun hashCode(): Int = algorithm.hashCode() * HASH_FACTOR + value.hashCode()

    override fun toString(): String = "${algorithm.wireName}:$value"

    /**
     * Reading and making of checksums.
     *
     * @since 1.0.0
     */
    public companion object {
        private const val HASH_FACTOR: Int = 31

        /**
         * The checksum of [bytes], the result of [algorithm].
         *
         * @param algorithm the algorithm.
         * @param bytes the result of the algorithm.
         * @return the checksum.
         * @throws IllegalArgumentException if [bytes] does not have the [ChecksumAlgorithm.length] of [algorithm].
         * @since 1.0.0
         */
        public fun of(algorithm: ChecksumAlgorithm, bytes: ByteString): Checksum {
            require(bytes.size == algorithm.length) {
                "A ${algorithm.wireName} checksum has ${algorithm.length} bytes, but had ${bytes.size}"
            }
            return Checksum(algorithm, Base64.encode(bytes))
        }

        /**
         * Reads [text] as a checksum of [algorithm], as S3 writes it in a header or a document.
         *
         * @param algorithm the algorithm.
         * @param text the checksum.
         * @return the checksum, or `null` if [text] is not the Base64 of [ChecksumAlgorithm.length] bytes, optionally
         *   followed by `-` and a positive number of parts.
         * @since 1.0.0
         */
        public fun parseOrNull(algorithm: ChecksumAlgorithm, text: String): Checksum? {
            val encoded = text.substringBefore(PART_SEPARATOR)
            val parts = text.substringAfter(PART_SEPARATOR, missingDelimiterValue = "1").toIntOrNull()
            val isCounted = parts != null && parts > 0
            val decoded = (Base64.decode(encoded) as? Outcome.Success)?.value
            val isSized = decoded?.size == algorithm.length
            return Checksum(algorithm, text).takeIf { isSized && isCounted }
        }
    }
}

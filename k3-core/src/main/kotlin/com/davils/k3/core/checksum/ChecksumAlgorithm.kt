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

/**
 * An algorithm of the `x-amz-checksum-*` headers of S3.
 *
 * @property wireName the name S3 gives the algorithm, such as `CRC32C`.
 * @property length the length of a checksum in bytes.
 * @since 1.0.0
 */
public enum class ChecksumAlgorithm(public val wireName: String, public val length: Int) {
    /**
     * CRC32 of ISO-HDLC.
     *
     * @since 1.0.0
     */
    Crc32(wireName = "CRC32", length = 4),

    /**
     * CRC32C of Castagnoli, the default of K3.
     *
     * @since 1.0.0
     */
    Crc32c(wireName = "CRC32C", length = 4),

    /**
     * CRC64 of NVMe.
     *
     * @since 1.0.0
     */
    Crc64Nvme(wireName = "CRC64NVME", length = 8),

    /**
     * SHA-1, which S3 still accepts; it protects only against accidental change.
     *
     * @since 1.0.0
     */
    Sha1(wireName = "SHA1", length = 20),

    /**
     * SHA-256.
     *
     * @since 1.0.0
     */
    Sha256(wireName = "SHA256", length = 32),
    ;

    /**
     * The header that carries a checksum of this algorithm, such as `x-amz-checksum-crc32c`.
     *
     * @since 1.0.0
     */
    public val header: String get() = HEADER_PREFIX + wireName.lowercase()

    /**
     * Reading of algorithms.
     *
     * @since 1.0.0
     */
    public companion object {
        /**
         * The prefix of every checksum header.
         *
         * @since 1.0.0
         */
        public const val HEADER_PREFIX: String = "x-amz-checksum-"

        /**
         * The algorithm S3 names [name], ignoring case.
         *
         * @param name the name, such as `CRC32C`.
         * @return the algorithm, or `null` if S3 knows none of that name.
         * @since 1.0.0
         */
        public fun ofWireNameOrNull(name: String): ChecksumAlgorithm? =
            entries.firstOrNull { algorithm -> algorithm.wireName.equals(name, ignoreCase = true) }
    }
}

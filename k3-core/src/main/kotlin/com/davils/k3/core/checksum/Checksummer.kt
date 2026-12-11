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

@file:OptIn(LegacyCryptography::class)

package com.davils.k3.core.checksum

import com.davils.k3.core.checksum.internal.ChecksumFunction
import com.davils.k3.core.checksum.internal.Crc64NvmeFunction
import com.davils.k3.core.checksum.internal.DigestChecksumFunction
import com.davils.k3.core.checksum.internal.Digesting
import com.davils.k3.core.checksum.internal.ZipChecksumFunction
import com.davils.krypt.core.LegacyCryptography
import com.davils.krypt.core.algorithm.DigestAlgorithm
import kotlinx.io.bytestring.ByteString
import java.util.zip.CRC32
import java.util.zip.CRC32C

/**
 * Computes a checksum over bytes that arrive in pieces. A checksummer is not thread-safe and is finished once.
 *
 * @property algorithm the algorithm.
 * @since 1.0.0
 */
public class Checksummer private constructor(
    public val algorithm: ChecksumAlgorithm,
    private val function: ChecksumFunction,
) {
    private var isFinished: Boolean = false

    /**
     * Adds [bytes].
     *
     * @param bytes the bytes.
     * @return this checksummer.
     * @throws IllegalStateException if this checksummer was finished.
     * @since 1.0.0
     */
    public fun update(bytes: ByteString): Checksummer {
        val array = bytes.toByteArray()
        return update(bytes = array, offset = 0, length = array.size)
    }

    /**
     * Adds [length] bytes of [bytes] from [offset].
     *
     * @param bytes the bytes.
     * @param offset the first byte to add.
     * @param length the number of bytes to add.
     * @return this checksummer.
     * @throws IndexOutOfBoundsException if the range lies outside [bytes].
     * @throws IllegalStateException if this checksummer was finished.
     * @since 1.0.0
     */
    public fun update(bytes: ByteArray, offset: Int = 0, length: Int = bytes.size - offset): Checksummer {
        check(!isFinished) { "A checksummer is finished once" }
        if (offset < 0 || length < 0 || offset > bytes.size - length) {
            throw IndexOutOfBoundsException("The range lies outside the ${bytes.size} bytes")
        }
        function.update(bytes, offset, length)
        return this
    }

    /**
     * Finishes the checksum.
     *
     * @return the checksum of every byte added.
     * @throws IllegalStateException if this checksummer was finished before.
     * @since 1.0.0
     */
    public fun finish(): Checksum {
        check(!isFinished) { "A checksummer is finished once" }
        isFinished = true
        return Checksum.of(algorithm, ByteString(function.finish()))
    }

    override fun toString(): String = "Checksummer(${algorithm.wireName})"

    /**
     * Making of checksummers.
     *
     * @since 1.0.0
     */
    public companion object {
        /**
         * A new checksummer of [algorithm].
         *
         * @param algorithm the algorithm.
         * @return the checksummer.
         * @since 1.0.0
         */
        public fun of(algorithm: ChecksumAlgorithm): Checksummer = Checksummer(algorithm, functionOf(algorithm))

        private fun functionOf(algorithm: ChecksumAlgorithm): ChecksumFunction = when (algorithm) {
            ChecksumAlgorithm.Crc32 -> ZipChecksumFunction(CRC32())
            ChecksumAlgorithm.Crc32c -> ZipChecksumFunction(CRC32C())
            ChecksumAlgorithm.Crc64Nvme -> Crc64NvmeFunction()
            ChecksumAlgorithm.Sha1 -> DigestChecksumFunction(Digesting.digester(DigestAlgorithm.Sha1))
            ChecksumAlgorithm.Sha256 -> DigestChecksumFunction(Digesting.digester(DigestAlgorithm.Sha256))
        }
    }
}

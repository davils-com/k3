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

package com.davils.k3.client.internal.engine

import com.davils.k3.client.uploads.UploadedPart
import com.davils.k3.core.checksum.Checksum
import com.davils.k3.core.checksum.ChecksumAlgorithm
import com.davils.k3.core.contract.multipart.CompletedPart
import com.davils.k3.core.contract.multipart.CopiedPart

internal object PartChecksums {
    fun completed(part: UploadedPart): CompletedPart {
        val checksum = part.checksum

        fun valueOf(algorithm: ChecksumAlgorithm): String? {
            val matching = checksum?.takeIf { found -> found.algorithm == algorithm }
            return matching?.value
        }
        return CompletedPart(
            partNumber = part.number.value,
            eTag = part.eTag,
            checksumCrc32 = valueOf(ChecksumAlgorithm.Crc32),
            checksumCrc32c = valueOf(ChecksumAlgorithm.Crc32c),
            checksumCrc64Nvme = valueOf(ChecksumAlgorithm.Crc64Nvme),
            checksumSha1 = valueOf(ChecksumAlgorithm.Sha1),
            checksumSha256 = valueOf(ChecksumAlgorithm.Sha256),
        )
    }

    fun copied(part: CopiedPart, algorithm: ChecksumAlgorithm): Checksum? {
        val value = when (algorithm) {
            ChecksumAlgorithm.Crc32 -> part.checksumCrc32
            ChecksumAlgorithm.Crc32c -> part.checksumCrc32c
            ChecksumAlgorithm.Crc64Nvme -> part.checksumCrc64Nvme
            ChecksumAlgorithm.Sha1 -> part.checksumSha1
            ChecksumAlgorithm.Sha256 -> part.checksumSha256
        }
        return value?.let { text -> Checksum.parseOrNull(algorithm, text) }
    }
}

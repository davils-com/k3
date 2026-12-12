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

package com.davils.k3.transfer.internal.store

import com.davils.k3.core.checksum.Checksum
import com.davils.k3.core.checksum.ChecksumAlgorithm
import com.davils.k3.core.contract.multipart.PartSummary

internal object ChecksumFields {
    fun of(summary: PartSummary, algorithm: ChecksumAlgorithm): Checksum? = of(
        algorithm = algorithm,
        crc32 = summary.checksumCrc32,
        crc32c = summary.checksumCrc32c,
        crc64Nvme = summary.checksumCrc64Nvme,
        sha1 = summary.checksumSha1,
        sha256 = summary.checksumSha256,
    )

    fun of(
        algorithm: ChecksumAlgorithm,
        crc32: String?,
        crc32c: String?,
        crc64Nvme: String?,
        sha1: String?,
        sha256: String?,
    ): Checksum? {
        val text = when (algorithm) {
            ChecksumAlgorithm.Crc32 -> crc32
            ChecksumAlgorithm.Crc32c -> crc32c
            ChecksumAlgorithm.Crc64Nvme -> crc64Nvme
            ChecksumAlgorithm.Sha1 -> sha1
            ChecksumAlgorithm.Sha256 -> sha256
        }
        return text?.let { found -> Checksum.parseOrNull(algorithm, found) }
    }
}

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

/**
 * The checksum of [bytes].
 *
 * @receiver the algorithm.
 * @param bytes the bytes.
 * @return the checksum.
 * @since 1.0.0
 */
public fun ChecksumAlgorithm.checksum(bytes: ByteString): Checksum {
    val checksummer = Checksummer.of(this)
    return checksummer.update(bytes).finish()
}

/**
 * The composite checksum of an object made from [parts]: the checksum of the bytes of every part checksum in order,
 * followed by `-` and the number of parts, as S3 computes it for a multipart upload.
 *
 * @param algorithm the algorithm of every part.
 * @param parts the checksums of the parts, in the order of their part numbers.
 * @return the composite checksum.
 * @throws IllegalArgumentException if [parts] is empty, a part is of another algorithm or a part is composite itself.
 * @since 1.0.0
 */
public fun compositeChecksum(algorithm: ChecksumAlgorithm, parts: List<Checksum>): Checksum {
    require(parts.isNotEmpty()) { "A composite checksum needs at least one part" }
    require(parts.all { part -> part.algorithm == algorithm && part.isFullObject }) {
        "Every part is a full checksum of ${algorithm.wireName}"
    }
    val checksummer = Checksummer.of(algorithm)
    parts.forEach { part -> checksummer.update((Base64.decode(part.value) as Outcome.Success).value) }
    val combined = checksummer.finish()
    return Checksum(algorithm, "${combined.value}-${parts.size}")
}

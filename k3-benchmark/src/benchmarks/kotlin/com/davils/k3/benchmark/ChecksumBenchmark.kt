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
package com.davils.k3.benchmark

import com.davils.k3.core.checksum.Checksum
import com.davils.k3.core.checksum.ChecksumAlgorithm
import com.davils.k3.core.checksum.checksum
import kotlinx.benchmark.Benchmark
import kotlinx.benchmark.Param
import kotlinx.benchmark.Scope
import kotlinx.benchmark.Setup
import kotlinx.benchmark.State
import kotlinx.io.bytestring.ByteString

private const val MIB: Int = 1024 * 1024

@State(Scope.Benchmark)
class ChecksumBenchmark {
    @Param("Crc32", "Crc32c", "Crc64Nvme", "Sha1", "Sha256")
    var algorithm: String = ""

    private var chosen: ChecksumAlgorithm = ChecksumAlgorithm.Crc32c
    private val content: ByteString = Samples.bytesOf(MIB)

    @Setup
    fun prepare() {
        chosen = ChecksumAlgorithm.entries.single { entry -> entry.name == algorithm }
    }

    @Benchmark
    fun mebibyte(): Checksum = chosen.checksum(content)
}

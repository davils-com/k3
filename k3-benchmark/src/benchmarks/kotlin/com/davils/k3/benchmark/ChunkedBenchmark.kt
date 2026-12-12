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

import com.davils.k3.auth.request.HttpRequest
import com.davils.k3.auth.request.Method
import com.davils.k3.auth.signing.Payload
import com.davils.k3.auth.signing.SigV4
import com.davils.k3.auth.signing.UnsignedChunks
import com.davils.k3.core.checksum.ChecksumAlgorithm
import com.davils.k3.core.checksum.checksum
import com.davils.k3.core.model.Region
import kotlinx.benchmark.Benchmark
import kotlinx.benchmark.Scope
import kotlinx.benchmark.State
import kotlinx.io.bytestring.ByteString

private const val CHUNK: Int = 64 * 1024
private const val CHUNKS: Int = 16

@State(Scope.Benchmark)
class ChunkedBenchmark {
    private val signer = SigV4(Region.UsEast1)
    private val piece: ByteString = Samples.bytesOf(CHUNK)
    private val request = HttpRequest(method = Method.Put, target = Samples.target)

    @Benchmark
    fun signedMebibyte(): Int = Samples.inline {
        val signed = signer.sign(
            request = request,
            credentials = Samples.credentials,
            at = Samples.moment,
            payload = Payload.StreamingWithTrailer,
        )
        val chunks = checkNotNull(signed.chunks) { "A streaming payload signs its chunks" }
        var size = 0
        repeat(CHUNKS) { size += chunks.chunk(piece).size }
        size + chunks.finish(ChecksumAlgorithm.Crc32c.checksum(piece)).size
    }

    @Benchmark
    fun unsignedMebibyte(): Int {
        var size = 0
        repeat(CHUNKS) { size += UnsignedChunks.chunk(piece).size }
        return size + UnsignedChunks.finish(ChecksumAlgorithm.Crc32c.checksum(piece)).size
    }
}

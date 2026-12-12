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

@file:OptIn(ExperimentalAtomicApi::class)

package com.davils.k3.client.internal.execution

import com.davils.k3.auth.signing.ChunkSigner
import com.davils.k3.auth.signing.ChunkedLength
import com.davils.k3.core.checksum.Checksummer
import com.davils.kore.core.failure.attempted
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.FlowCollector
import kotlinx.coroutines.flow.flow
import kotlinx.io.Buffer
import kotlinx.io.bytestring.ByteString
import kotlinx.io.readByteString
import kotlinx.io.write
import kotlin.concurrent.atomics.AtomicReference
import kotlin.concurrent.atomics.ExperimentalAtomicApi

internal class ChunkedBody(private val stream: Content.Stream, private val signer: ChunkSigner) {
    private val failure = AtomicReference<Throwable?>(null)

    val length: Long = ChunkedLength.signed(
        decodedLength = stream.length,
        chunkSize = CHUNK_SIZE,
        trailer = stream.checksum,
    )

    val isMisSized: Boolean get() = failure.load() is MisSized

    val thrown: Throwable? get() = failure.load()?.takeIf { found -> found !is MisSized }

    fun encoded(): Flow<ByteString> = flow {
        val result = attempted { encode(this) }
        result.exceptionOrNull()?.let { thrown ->
            failure.store(thrown)
            throw thrown
        }
    }

    private suspend fun encode(collector: FlowCollector<ByteString>) {
        val checksummer = Checksummer.of(stream.checksum)
        var total = 0L
        Buffer().use { buffer ->
            stream.chunks().collect { piece ->
                total += piece.size
                if (total > stream.length) throw MisSized()
                buffer.write(piece)
                while (buffer.size >= CHUNK_SIZE) collector.emit(signed(checksummer, buffer.readByteString(CHUNK_SIZE)))
            }
            if (total != stream.length) throw MisSized()
            if (buffer.size > 0) collector.emit(signed(checksummer, buffer.readByteString()))
        }
        collector.emit(signer.finish(checksummer.finish()))
    }

    private suspend fun signed(checksummer: Checksummer, data: ByteString): ByteString {
        checksummer.update(data)
        return signer.chunk(data)
    }

    private class MisSized : RuntimeException("The body is not of its declared length")

    companion object {
        const val CHUNK_SIZE: Int = 64 * 1_024
        const val ENCODING: String = "aws-chunked"
    }
}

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

package com.davils.k3.transfer.internal.download

import com.davils.k3.client.objects.ObjectHead
import com.davils.k3.core.checksum.Checksum
import com.davils.k3.core.checksum.Checksummer
import com.davils.k3.core.failure.Failure
import com.davils.k3.transfer.internal.engine.Fault
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.io.bytestring.ByteString

private const val SIZE_MISMATCH: String = "the object arrived with another size than its head named"

internal object Verified {
    fun of(chunks: Flow<ByteString>, head: ObjectHead): Flow<ByteString> = flow {
        val expected = head.checksums.filter { checksum -> checksum.isFullObject }
        val checksummers = expected.map { checksum -> Checksummer.of(checksum.algorithm) }
        var held: ByteString? = null
        var total = 0L
        chunks.collect { chunk ->
            checksummers.forEach { checksummer -> checksummer.update(chunk) }
            total += chunk.size
            held?.let { previous -> emit(previous) }
            held = chunk
        }
        if (total != head.size) throw Fault(Failure.Malformed(SIZE_MISMATCH))
        expected.zip(checksummers).forEach { (checksum, checksummer) ->
            verify(expected = checksum, actual = checksummer.finish())
        }
        held?.let { last -> emit(last) }
    }

    fun verify(expected: Checksum, actual: Checksum) {
        if (expected.value == actual.value) return
        val mismatch = Failure.ChecksumMismatch(
            algorithm = expected.algorithm,
            expected = expected.value,
            actual = actual.value,
        )
        throw Fault(mismatch)
    }
}

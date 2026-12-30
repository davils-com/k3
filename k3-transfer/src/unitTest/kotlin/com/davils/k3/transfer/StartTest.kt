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
package com.davils.k3.transfer

import com.davils.k3.client.objects.CopySource
import com.davils.k3.core.model.ObjectKey
import com.davils.k3.transfer.checkpoint.memoryCheckpoints
import com.davils.k3.transfer.fixture.ABORT
import com.davils.k3.transfer.fixture.BrokenCheckpoints
import com.davils.k3.transfer.fixture.CHUNKS_OF_LARGE
import com.davils.k3.transfer.fixture.FakeStore
import com.davils.k3.transfer.fixture.Gate
import com.davils.k3.transfer.fixture.HeldCheckpoints
import com.davils.k3.transfer.fixture.MIB
import com.davils.k3.transfer.fixture.THREE_PARTS
import com.davils.k3.transfer.fixture.bucket
import com.davils.k3.transfer.fixture.bytesOf
import com.davils.k3.transfer.fixture.key
import com.davils.k3.transfer.fixture.parted
import com.davils.k3.transfer.fixture.supervised
import com.davils.k3.transfer.fixture.transferOf
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.flow.flow

private const val START: String = "start"

private fun FakeStore.shouldKeepNoUpload() {
    count(START) shouldBe 1
    count(ABORT) shouldBe 1
}

class StartTest : FunSpec({
    context("an upload S3 has just started") {
        test("is aborted when the transfer of a known size is cancelled") {
            val gate = Gate()
            val store = FakeStore()
            store.afterStart = gate::pass
            val transfer = transferOf(store, this) { parted() }

            gate.cancelledAt(transfer.upload(bucket, key, TransferSource.Bytes(bytesOf(THREE_PARTS))))

            store.shouldKeepNoUpload()
        }

        test("is aborted when the transfer of a stream is cancelled") {
            val gate = Gate()
            val store = FakeStore()
            store.afterStart = gate::pass
            val transfer = transferOf(store, this) { parted() }
            val chunks = flow { repeat(CHUNKS_OF_LARGE) { emit(bytesOf(MIB)) } }

            gate.cancelledAt(transfer.upload(bucket, key, TransferSource.Chunks(chunks)))

            store.shouldKeepNoUpload()
        }

        test("is aborted when a copy is cancelled") {
            val gate = Gate()
            val store = FakeStore()
            store.store(key.value, bytesOf(THREE_PARTS))
            store.afterStart = gate::pass
            val transfer = transferOf(store, this) { parted() }

            gate.cancelledAt(transfer.copy(CopySource(bucket, key), bucket, ObjectKey.parse("copy.bin")))

            store.shouldKeepNoUpload()
        }

        test("is aborted when the transfer is cancelled while its checkpoint is saved") {
            val gate = Gate()
            val store = FakeStore()
            val transfer = transferOf(store, this) {
                parted()
                checkpoints = HeldCheckpoints(memoryCheckpoints(), gate)
            }

            gate.cancelledAt(transfer.upload(bucket, key, TransferSource.Bytes(bytesOf(THREE_PARTS))))

            store.shouldKeepNoUpload()
        }

        test("is aborted when the store of the checkpoints throws") {
            val store = FakeStore()
            val transfer = transferOf(store, supervised()) {
                parted()
                checkpoints = BrokenCheckpoints()
            }

            val job = transfer.upload(bucket, key, TransferSource.Bytes(bytesOf(THREE_PARTS)))

            shouldThrow<IllegalStateException> { job.await() }
            store.shouldKeepNoUpload()
        }
    }
})

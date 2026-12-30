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

import com.davils.k3.client.uploads.UploadOptions
import com.davils.k3.core.failure.Failure
import com.davils.k3.core.model.Metadata
import com.davils.k3.transfer.fixture.ABORT
import com.davils.k3.transfer.fixture.CHUNKS_OF_LARGE
import com.davils.k3.transfer.fixture.COMPLETE
import com.davils.k3.transfer.fixture.FakeStore
import com.davils.k3.transfer.fixture.MIB
import com.davils.k3.transfer.fixture.PARTS_OF_LARGE
import com.davils.k3.transfer.fixture.SMALL
import com.davils.k3.transfer.fixture.TAG
import com.davils.k3.transfer.fixture.THREE_PARTS
import com.davils.k3.transfer.fixture.TINY
import com.davils.k3.transfer.fixture.TWO_PARTS
import com.davils.k3.transfer.fixture.UPLOAD
import com.davils.k3.transfer.fixture.broken
import com.davils.k3.transfer.fixture.bucket
import com.davils.k3.transfer.fixture.bytesOf
import com.davils.k3.transfer.fixture.fails
import com.davils.k3.transfer.fixture.key
import com.davils.k3.transfer.fixture.memory
import com.davils.k3.transfer.fixture.parted
import com.davils.k3.transfer.fixture.succeeds
import com.davils.k3.transfer.fixture.success
import com.davils.k3.transfer.fixture.supervised
import com.davils.k3.transfer.fixture.transferOf
import com.davils.k3.transfer.fixture.usingFiles
import com.davils.kapi.runtime.core.negotiation.MediaType
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContain
import io.kotest.matchers.collections.shouldNotContain
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.io.Buffer
import kotlinx.io.bytestring.ByteString
import kotlinx.io.readByteString
import kotlinx.io.write

private const val CHUNKS_OF_LONG: Int = 12

private fun joined(vararg chunks: ByteString): ByteString = Buffer().use { buffer ->
    chunks.forEach { chunk -> buffer.write(chunk) }
    buffer.readByteString()
}

class UploadTest : FunSpec({
    context("bytes") {
        test("upload a small source in one request and report its progress") {
            val store = FakeStore()
            val job = transferOf(store, this).upload(bucket, key, TransferSource.Bytes(bytesOf(SMALL)))

            job.await().success().eTag shouldBe TAG
            store.calls shouldBe listOf("put")
            store.stored(key.value)?.bytes shouldBe bytesOf(SMALL)
            job.progress.value shouldBe TransferProgress(
                transferredBytes = 10,
                totalBytes = 10,
                completedParts = 1,
                totalParts = 1,
                isDone = true,
            )
        }

        test("upload a large source in parts and complete them in order") {
            val store = FakeStore()
            val content = bytesOf(THREE_PARTS)
            val transfer = transferOf(store, this) { parted() }
            val job = transfer.upload(bucket, key, TransferSource.Bytes(content))

            job.await().success()
            store.count(UPLOAD) shouldBe PARTS_OF_LARGE
            store.calls.last() shouldBe COMPLETE
            store.stored(key.value)?.bytes shouldBe content
            job.progress.value.totalParts shouldBe PARTS_OF_LARGE
            job.progress.value.transferredBytes shouldBe content.size.toLong()
        }

        test("hand the metadata and the media type to the object") {
            val store = FakeStore()
            val options = UploadOptions(
                metadata = Metadata.of(mapOf("a" to "b")),
                mediaType = MediaType.parse("image/png"),
            )

            val transfer = transferOf(store, this)

            val pending = transfer.upload(
                bucket = bucket,
                key = key,
                source = TransferSource.Bytes(bytesOf(TINY)),
                options = options,
            )

            pending.succeeds()

            store.stored(key.value)?.metadata shouldBe options.metadata
            store.stored(key.value)?.mediaType shouldBe options.mediaType
        }

        test("abort the upload when a part fails and no checkpoint is kept") {
            val store = FakeStore()
            store.failures["upload:2"] = broken
            val transfer = transferOf(store, this) { parted() }

            transfer.upload(bucket, key, TransferSource.Bytes(bytesOf(THREE_PARTS))).fails<Failure.Refused>()

            store.calls shouldContain ABORT
            store.calls shouldNotContain COMPLETE
        }

        test("abort the upload when its completion fails") {
            val store = FakeStore()
            store.failures["complete"] = broken
            val transfer = transferOf(store, this) { parted() }

            transfer.upload(bucket, key, TransferSource.Bytes(bytesOf(TWO_PARTS))).fails<Failure.Refused>()

            store.calls shouldContain ABORT
        }

        test("fail when the upload cannot start or the single request fails") {
            val store = FakeStore()
            store.failures["start"] = Failure.Refused("no")
            store.failures["put"] = Failure.Refused("no")
            val transfer = transferOf(store, this) { parted() }

            transfer.upload(bucket, key, TransferSource.Bytes(bytesOf(TWO_PARTS))).fails<Failure.Refused>()
            transfer.upload(bucket, key, TransferSource.Bytes(bytesOf(TINY))).fails<Failure.Refused>()
        }
    }

    context("files") {
        test("upload a file in one request and in parts") {
            usingFiles { files ->
                val small = bytesOf(100)
                val large = bytesOf(THREE_PARTS)
                files.write(memory("small.bin"), flowOf(small))
                files.write(memory("large.bin"), flowOf(large))
                val store = FakeStore()
                val transfer = transferOf(store, this) { parted() }

                transfer.upload(bucket, key, TransferSource.File(files, memory("small.bin"))).succeeds()
                store.stored(key.value)?.bytes shouldBe small
                transfer.upload(bucket, key, TransferSource.File(files, memory("large.bin"))).succeeds()
                store.stored(key.value)?.bytes shouldBe large
            }
        }

        test("fail with a storage failure for a missing file or a directory") {
            usingFiles { files ->
                files.createDirectory(memory("folder"))
                val transfer = transferOf(FakeStore(), this)

                transfer
                    .upload(bucket, key, TransferSource.File(files, memory("none.bin")))
                    .fails<Failure.Storage>()
                transfer
                    .upload(bucket, key, TransferSource.File(files, memory("folder")))
                    .fails<Failure.Storage>()
            }
        }
    }

    context("changing files") {
        test("fail when the file shrinks or disappears while its parts are read") {
            usingFiles { files ->
                val path = memory("moving.bin")
                val store = FakeStore()
                val transfer = transferOf(store, this) {
                    parted()
                    concurrency = 1
                }
                files.write(path, flowOf(bytesOf(THREE_PARTS)))
                store.beforeUpload = { number -> if (number == 1) files.write(path, flowOf(bytesOf(TWO_PARTS))) }

                transfer.upload(bucket, key, TransferSource.File(files, path)).fails<Failure.Storage>()

                files.write(path, flowOf(bytesOf(THREE_PARTS)))
                store.beforeUpload = { number -> if (number == 1) files.delete(path) }
                transfer.upload(bucket, key, TransferSource.File(files, path)).fails<Failure.Storage>()
            }
        }
    }

    context("chunks") {
        test("rethrow a stream that fails before its first chunk") {
            val store = FakeStore()
            val transfer = transferOf(store, supervised())

            shouldThrow<IllegalStateException> {
                transfer.upload(bucket, key, TransferSource.Chunks(flow { error("no data") })).await()
            }
            store.calls shouldBe emptyList()
        }

        test("upload a short stream in one request") {
            val store = FakeStore()
            val transfer = transferOf(store, this)

            transfer.upload(bucket, key, TransferSource.Chunks(flowOf(bytesOf(TINY), bytesOf(SMALL)))).succeeds()
            store.bytesAt(key) shouldBe joined(bytesOf(TINY), bytesOf(SMALL))
            transfer.upload(bucket, key, TransferSource.Chunks(emptyFlow())).succeeds()
            store.bytesAt(key) shouldBe ByteString()
            store.calls shouldBe listOf("put", "put")
        }

        test("upload a long stream in parts as it arrives") {
            val store = FakeStore()
            val chunk = bytesOf(MIB)
            val transfer = transferOf(store, this) { parted() }

            val pending = transfer.upload(
                bucket,
                key,
                TransferSource.Chunks(flow { repeat(CHUNKS_OF_LONG) { emit(chunk) } }),
            )

            pending.succeeds()

            store.count(UPLOAD) shouldBe PARTS_OF_LARGE
            store.bytesAt(key)?.size shouldBe CHUNKS_OF_LONG * MIB
        }

        test("rethrow a stream that fails while its parts are uploaded and abort its upload") {
            val store = FakeStore()
            val uploading = CompletableDeferred<Unit>()
            store.beforeUpload = { uploading.complete(Unit) }
            val transfer = transferOf(store, supervised()) { parted() }
            val failing = flow {
                repeat(CHUNKS_OF_LARGE) { emit(bytesOf(MIB)) }
                uploading.await()
                error("source broke")
            }

            shouldThrow<IllegalStateException> { transfer.upload(bucket, key, TransferSource.Chunks(failing)).await() }
            store.calls shouldContain ABORT
            store.calls shouldNotContain COMPLETE
        }

        test("rethrow a stream that fails before its first part and send nothing") {
            val store = FakeStore()
            val transfer = transferOf(store, supervised()) { parted() }
            val failing = flow {
                emit(bytesOf(MIB))
                error("source broke")
            }

            shouldThrow<IllegalStateException> { transfer.upload(bucket, key, TransferSource.Chunks(failing)).await() }
            store.calls.shouldBeEmpty()
        }
    }
})

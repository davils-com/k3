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

import com.davils.k3.client.objects.ObjectHead
import com.davils.k3.core.checksum.Checksum
import com.davils.k3.core.checksum.ChecksumAlgorithm
import com.davils.k3.core.checksum.checksum
import com.davils.k3.core.checksum.compositeChecksum
import com.davils.k3.core.failure.Failure
import com.davils.k3.transfer.fixture.FakeStore
import com.davils.k3.transfer.fixture.PARTS_OF_LARGE
import com.davils.k3.transfer.fixture.SMALL
import com.davils.k3.transfer.fixture.Stored
import com.davils.k3.transfer.fixture.TAG
import com.davils.k3.transfer.fixture.THREE_PARTS
import com.davils.k3.transfer.fixture.TINY
import com.davils.k3.transfer.fixture.VERSION
import com.davils.k3.transfer.fixture.bucket
import com.davils.k3.transfer.fixture.bytesOf
import com.davils.k3.transfer.fixture.fails
import com.davils.k3.transfer.fixture.key
import com.davils.k3.transfer.fixture.memory
import com.davils.k3.transfer.fixture.parted
import com.davils.k3.transfer.fixture.succeeds
import com.davils.k3.transfer.fixture.success
import com.davils.k3.transfer.fixture.transferOf
import com.davils.k3.transfer.fixture.usingFiles
import com.davils.k3.transfer.internal.store.FetchedPiece
import com.davils.k3.transfer.internal.store.Piece
import com.davils.katalog.core.file.FileResult
import com.davils.katalog.core.path.Path
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import kotlinx.coroutines.flow.toList
import kotlinx.io.Buffer
import kotlinx.io.bytestring.ByteString
import kotlinx.io.readByteString
import kotlinx.io.write
import java.util.concurrent.CopyOnWriteArrayList

private val PART: Int = TransferBuilder.MINIMUM_PART_SIZE.toInt()
private const val BEYOND_HELD_PARTS: Long = 3L * TransferBuilder.MAXIMUM_PART_SIZE

private fun ObjectHead.sized(size: Long, unversioned: Boolean = false): ObjectHead = ObjectHead(
    key = key,
    size = size,
    eTag = eTag,
    lastModified = lastModified,
    mediaType = mediaType,
    metadata = metadata,
    versionId = versionId.takeUnless { unversioned },
    storageClass = storageClass,
    checksums = checksums,
    parts = parts,
    lock = lock,
    tagCount = tagCount,
)

private fun joined(chunks: List<ByteString>): ByteString = Buffer().use { buffer ->
    chunks.forEach { chunk -> buffer.write(chunk) }
    buffer.readByteString()
}

private fun FakeStore.composite(bytes: ByteString) {
    val parts = listOf(
        bytes.substring(startIndex = 0, endIndex = PART),
        bytes.substring(startIndex = PART, endIndex = bytes.size),
    )
    val checksums = parts.map { part -> ChecksumAlgorithm.Crc32c.checksum(part) }
    objects[key.value] = Stored(
        bytes = bytes,
        checksums = listOf(compositeChecksum(ChecksumAlgorithm.Crc32c, checksums)),
        parts = mapOf(1 to parts[0], 2 to parts[1]),
    )
}

class DownloadTest : FunSpec({
    context("ranges") {
        test("download an object in ordered ranges pinned to its version and entity tag") {
            val store = FakeStore()
            val content = bytesOf(THREE_PARTS)
            store.store(key.value, content)
            val received = CopyOnWriteArrayList<ByteString>()
            val transfer = transferOf(store, this) { parted() }

            val job = transfer.download(bucket, key, TransferTarget.Sink { chunk -> received += chunk })

            job.await().success().size shouldBe content.size.toLong()
            joined(received) shouldBe content
            store.reads shouldHaveSize PARTS_OF_LARGE
            store.reads.map { request -> request.eTag to request.versionId }.toSet() shouldBe setOf(TAG to VERSION)
            job.progress.value.completedParts shouldBe PARTS_OF_LARGE
        }

        test("withhold the last chunk and fail when the full-object checksum does not match") {
            val store = FakeStore()
            val content = bytesOf(THREE_PARTS)
            store.store(key.value, content, checksums = listOf(ChecksumAlgorithm.Crc32c.checksum(bytesOf(1))))
            val received = CopyOnWriteArrayList<ByteString>()
            val transfer = transferOf(store, this) { parted() }

            val job = transfer.download(bucket, key, TransferTarget.Sink { chunk -> received += chunk })

            job.fails<Failure.ChecksumMismatch>()
            received shouldHaveSize 2
        }

        test("fail when a range or the whole object arrives with another size") {
            val store = FakeStore()
            store.store(key.value, bytesOf(SMALL))
            val transfer = transferOf(store, this)
            store.pieces = { _, piece ->
                FetchedPiece(
                    checksums = piece.checksums,
                    content = piece.content.substring(startIndex = 0, endIndex = TINY),
                )
            }

            transfer.download(bucket, key, TransferTarget.Sink {}).fails<Failure.Malformed>()
        }

        test("fail when the head or a read fails") {
            val store = FakeStore()
            store.store(key.value, bytesOf(SMALL))
            val transfer = transferOf(store, this)
            store.failures["read"] = Failure.Refused("down")

            transfer.download(bucket, key, TransferTarget.Sink {}).fails<Failure.Refused>()
            store.failures["head"] = Failure.Refused("down")
            transfer.download(bucket, key, TransferTarget.Sink {}).fails<Failure.Refused>()
        }

        test("fetch one range at a time and pin the version a caller names when the head carries none") {
            val store = FakeStore()
            store.store(key.value, bytesOf(THREE_PARTS))
            store.heads = { head -> head.sized(head.size, unversioned = true) }
            val transfer = transferOf(store, this) {
                parted()
                concurrency = 1
            }

            val pending = transfer.download(
                bucket = bucket,
                key = key,
                target = TransferTarget.Sink {},
                versionId = VERSION,
            )

            pending.succeeds()

            store.reads.map { request -> request.versionId }.toSet() shouldBe setOf(VERSION)
        }

        test("download an empty object without a read") {
            val store = FakeStore()
            store.store(key.value, ByteString())

            val transfer = transferOf(store, this)

            transfer.download(bucket, key, TransferTarget.Sink {}).succeeds()

            store.reads shouldHaveSize 0
        }
    }

    context("parts") {
        test("download an object with a composite checksum part by part and verify every part") {
            val store = FakeStore()
            val content = bytesOf(THREE_PARTS)
            store.composite(content)
            val received = CopyOnWriteArrayList<ByteString>()

            val transfer = transferOf(store, this)

            transfer.download(bucket, key, TransferTarget.Sink { chunk -> received += chunk }).succeeds()

            joined(received) shouldBe content
            store.reads shouldHaveSize 2
        }

        test("fail when a part does not match its checksum or the parts do not add up") {
            val store = FakeStore()
            store.composite(bytesOf(THREE_PARTS))
            val transfer = transferOf(store, this)
            store.pieces = { _, piece -> FetchedPiece(piece.checksums, bytesOf(piece.content.size, seed = 3)) }

            transfer.download(bucket, key, TransferTarget.Sink {}).fails<Failure.ChecksumMismatch>()
            store.pieces = { _, piece -> piece }
            store.heads = { head -> head.sized(head.size + 1) }
            transfer.download(bucket, key, TransferTarget.Sink {}).fails<Failure.Malformed>()
        }
    }

    context("large objects") {
        test("read ranges when the parts of an object would be larger than a part may be held") {
            val store = FakeStore()
            store.composite(bytesOf(THREE_PARTS))
            store.heads = { head -> head.sized(BEYOND_HELD_PARTS) }
            store.failures["read"] = Failure.Refused("stop")

            val transfer = transferOf(store, this)

            transfer.download(bucket, key, TransferTarget.Sink {}).fails<Failure.Refused>()

            store.reads
                .first()
                .piece
                .shouldBeInstanceOf<Piece.Range>()
        }

        test("read ranges when an object names more parts than S3 allows") {
            val store = FakeStore()
            val content = bytesOf(SMALL)
            val crc = ChecksumAlgorithm.Crc32c.checksum(content).value
            store.store(
                key.value,
                content,
                checksums = listOfNotNull(Checksum.parseOrNull(ChecksumAlgorithm.Crc32c, "$crc-10001")),
            )

            val transfer = transferOf(store, this)

            transfer.download(bucket, key, TransferTarget.Sink {}).succeeds()

            store.reads
                .single()
                .piece
                .shouldBeInstanceOf<Piece.Range>()
        }
    }

    context("files") {
        test("write a download to a file") {
            usingFiles { files ->
                val store = FakeStore()
                val content = bytesOf(THREE_PARTS)
                store.store(key.value, content)
                val transfer = transferOf(store, this) { parted() }

                transfer.download(bucket, key, TransferTarget.File(files, memory("out/big.bin"))).succeeds()

                val chunks = files.read(memory("out/big.bin")).toList()
                val read = chunks.map { chunk -> chunk.shouldBeInstanceOf<FileResult.Success<ByteString>>().value }
                joined(read) shouldBe content
            }
        }

        test("leave no file when a download fails and report its failure") {
            usingFiles { files ->
                val store = FakeStore()
                store.store(
                    key.value,
                    bytesOf(SMALL),
                    checksums = listOf(ChecksumAlgorithm.Crc32c.checksum(bytesOf(1))),
                )
                val transfer = transferOf(store, this)

                val job = transfer.download(bucket, key, TransferTarget.File(files, memory("bad.bin")))

                job.fails<Failure.ChecksumMismatch>()
                files.stat(memory("bad.bin")).shouldBeInstanceOf<FileResult.Failure>()
            }
        }

        test("fail with a storage failure when the file cannot be written") {
            usingFiles { files ->
                val store = FakeStore()
                store.store(key.value, bytesOf(SMALL))

                val transfer = transferOf(store, this)

                val pending = transfer.download(
                    bucket,
                    key,
                    TransferTarget.File(files, Path.parse("other://x")),
                )

                pending.fails<Failure.Storage>()
            }
        }
    }
})

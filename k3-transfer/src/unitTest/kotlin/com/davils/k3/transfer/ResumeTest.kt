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
import com.davils.k3.core.checksum.ChecksumAlgorithm
import com.davils.k3.core.checksum.checksum
import com.davils.k3.core.contract.multipart.PartSummary
import com.davils.k3.core.failure.ErrorCode
import com.davils.k3.core.failure.Failure
import com.davils.k3.core.model.BucketName
import com.davils.k3.core.model.ObjectKey
import com.davils.k3.core.model.UploadId
import com.davils.k3.transfer.checkpoint.Checkpoint
import com.davils.k3.transfer.checkpoint.memoryCheckpoints
import com.davils.k3.transfer.fixture.ABORT
import com.davils.k3.transfer.fixture.CHUNKS_OF_LARGE
import com.davils.k3.transfer.fixture.FakeStore
import com.davils.k3.transfer.fixture.FixedCheckpoints
import com.davils.k3.transfer.fixture.MIB
import com.davils.k3.transfer.fixture.PARTS_OF_LARGE
import com.davils.k3.transfer.fixture.RESUME
import com.davils.k3.transfer.fixture.RecordingLogger
import com.davils.k3.transfer.fixture.SMALL
import com.davils.k3.transfer.fixture.TAG
import com.davils.k3.transfer.fixture.THREE_PARTS
import com.davils.k3.transfer.fixture.UPLOAD
import com.davils.k3.transfer.fixture.broken
import com.davils.k3.transfer.fixture.bucket
import com.davils.k3.transfer.fixture.bytesOf
import com.davils.k3.transfer.fixture.fails
import com.davils.k3.transfer.fixture.key
import com.davils.k3.transfer.fixture.parted
import com.davils.k3.transfer.fixture.succeeds
import com.davils.k3.transfer.fixture.supervised
import com.davils.k3.transfer.fixture.transferOf
import com.davils.kore.core.outcome.Outcome
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldContain
import io.kotest.matchers.collections.shouldNotContain
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.flow.flow
import kotlinx.io.bytestring.ByteString

private const val OTHER: String = "other"

private val other: ObjectKey = ObjectKey.parse(OTHER)

private val PART: Long = TransferBuilder.MINIMUM_PART_SIZE
private val content: ByteString = bytesOf(THREE_PARTS)

private fun summaryOf(number: Int, bytes: ByteString): PartSummary = PartSummary(
    partNumber = number,
    eTag = TAG,
    size = bytes.size.toLong(),
    checksumCrc32c = ChecksumAlgorithm.Crc32c.checksum(bytes).value,
)

private fun partOf(number: Int): ByteString {
    val start = (number - 1) * PART.toInt()
    return content.substring(startIndex = start, endIndex = minOf(a = content.size, b = start + PART.toInt()))
}

private fun checkpointOf(size: Long = content.size.toLong(), objectKey: ObjectKey = key): Checkpoint =
    Checkpoint(bucket = bucket, key = objectKey, uploadId = UploadId.parse("old"), size = size, partSize = PART)

class ResumeTest : FunSpec({
    context("checkpoints") {
        test("keep a failed upload and its checkpoint, then resume it and skip the parts S3 holds") {
            val store = FakeStore()
            val checkpoints = memoryCheckpoints()
            store.failures["upload:3"] = broken
            val transfer = transferOf(store, this) {
                parted()
                this.checkpoints = checkpoints
            }

            transfer.upload(bucket, key, TransferSource.Bytes(content)).fails<Failure.Refused>()
            store.calls shouldNotContain ABORT
            checkpoints.load(bucket, key).shouldNotBeNull().uploadId shouldBe UploadId.parse("u-1")

            store.failures.clear()
            store.calls.clear()
            store.listedParts = listOf(
                Outcome.Success(summaryOf(1, partOf(1))),
                Outcome.Success(summaryOf(2, partOf(2))),
            )
            transfer.upload(bucket, key, TransferSource.Bytes(content)).succeeds()

            store.count(UPLOAD) shouldBe 1
            store.stored(key.value)?.bytes shouldBe content
            checkpoints.load(bucket, key).shouldBeNull()
        }

        test("upload a listed part again when its content changed") {
            val store = FakeStore()
            val checkpoints = memoryCheckpoints()
            checkpoints.save(checkpointOf())
            store.listedParts = listOf(Outcome.Success(summaryOf(1, bytesOf(PART.toInt(), seed = 3))))
            val transfer = transferOf(store, this) {
                parted()
                this.checkpoints = checkpoints
            }

            transfer.upload(bucket, key, TransferSource.Bytes(content)).succeeds()

            val session = store.sessions.last()
            session.uploaded.keys shouldBe (1..PARTS_OF_LARGE).toSet()
            store.calls shouldNotContain "start"
        }

        test("upload a listed part again when its size differs or it names no checksum") {
            val store = FakeStore()
            val checkpoints = memoryCheckpoints()
            checkpoints.save(checkpointOf())
            store.listedParts = listOf(
                Outcome.Success(summaryOf(1, partOf(1).substring(startIndex = 0, endIndex = SMALL))),
                Outcome.Success(PartSummary(partNumber = 2, eTag = TAG, size = PART)),
            )
            val transfer = transferOf(store, this) {
                parted()
                this.checkpoints = checkpoints
            }

            transfer.upload(bucket, key, TransferSource.Bytes(content)).succeeds()

            store.count(UPLOAD) shouldBe PARTS_OF_LARGE
        }

        test("reuse listed parts checked with every algorithm") {
            ChecksumAlgorithm.entries.forEach { algorithm ->
                val store = FakeStore()
                val checkpoints = memoryCheckpoints()
                checkpoints.save(checkpointOf())
                val bytes = partOf(1)
                val value = algorithm.checksum(bytes).value
                store.listedParts = listOf(
                    Outcome.Success(
                        PartSummary(
                            partNumber = 1,
                            eTag = TAG,
                            size = bytes.size.toLong(),
                            checksumCrc32 = value.takeIf { algorithm == ChecksumAlgorithm.Crc32 },
                            checksumCrc32c = value.takeIf { algorithm == ChecksumAlgorithm.Crc32c },
                            checksumCrc64Nvme = value.takeIf { algorithm == ChecksumAlgorithm.Crc64Nvme },
                            checksumSha1 = value.takeIf { algorithm == ChecksumAlgorithm.Sha1 },
                            checksumSha256 = value.takeIf { algorithm == ChecksumAlgorithm.Sha256 },
                        ),
                    ),
                )
                store.uploadedParts[UploadId.parse("old")] = mutableMapOf(1 to bytes)
                val transfer = transferOf(store, this) {
                    parted()
                    this.checkpoints = checkpoints
                }

                val options = UploadOptions(checksum = algorithm)
                val pending = transfer.upload(
                    bucket = bucket,
                    key = key,
                    source = TransferSource.Bytes(content),
                    options = options,
                )
                pending.succeeds()

                store.count(UPLOAD) shouldBe 2
            }
        }

        test("start anew when the checkpoint names another bucket or key") {
            val store = FakeStore()
            val foreign = Checkpoint(
                bucket = BucketName.parse(OTHER),
                key = other,
                uploadId = UploadId.parse("old"),
                size = content.size.toLong(),
                partSize = PART,
            )
            listOf(
                foreign,
                checkpointOf(objectKey = other),
            ).forEach { stored ->
                val transfer = transferOf(store, this) {
                    parted()
                    checkpoints = FixedCheckpoints(stored)
                }

                transfer.upload(bucket, key, TransferSource.Bytes(content)).succeeds()
            }

            store.calls shouldNotContain RESUME
        }

        test("start anew when the checkpoint names another size or the upload is gone") {
            val store = FakeStore()
            val checkpoints = memoryCheckpoints()
            val transfer = transferOf(store, this) {
                parted()
                this.checkpoints = checkpoints
            }
            checkpoints.save(checkpointOf(size = 1))

            transfer.upload(bucket, key, TransferSource.Bytes(content)).succeeds()
            store.calls shouldNotContain RESUME

            checkpoints.save(checkpointOf())
            store.listedParts = listOf(Outcome.Failure(Failure.Service(status = 404, code = ErrorCode.NoSuchUpload)))
            store.calls.clear()
            transfer.upload(bucket, key, TransferSource.Bytes(content)).succeeds()
            store.calls shouldContain RESUME
            store.calls shouldContain "start"
        }

        test("fail when the parts of a checkpointed upload cannot be listed") {
            val store = FakeStore()
            val checkpoints = memoryCheckpoints()
            checkpoints.save(checkpointOf())
            store.listedParts = listOf(Outcome.Failure(Failure.Refused("down")))
            val transfer = transferOf(store, this) {
                parted()
                this.checkpoints = checkpoints
            }

            transfer.upload(bucket, key, TransferSource.Bytes(content)).fails<Failure.Refused>()
            checkpoints.load(bucket, key).shouldNotBeNull()
        }

        test("abort a failed upload and warn when its checkpoint was not saved") {
            val store = FakeStore()
            val logger = RecordingLogger()
            store.failures["upload"] = broken
            val transfer = transferOf(store, this) {
                parted()
                checkpoints = FixedCheckpoints(checkpoint = null, isSaved = false)
                this.logger = logger
            }

            transfer.upload(bucket, key, TransferSource.Bytes(content)).fails<Failure.Refused>()

            store.calls shouldContain ABORT
            logger.messages shouldContain "a checkpoint was not saved; the upload is aborted if it fails"
        }

        test("abort a failed stream even with checkpoints, since a stream is never resumed") {
            val store = FakeStore()
            val transfer = transferOf(store, supervised()) {
                parted()
                checkpoints = memoryCheckpoints()
            }
            store.failures["upload:2"] = broken
            val chunks = flow { repeat(CHUNKS_OF_LARGE) { emit(bytesOf(MIB)) } }

            transfer.upload(bucket, key, TransferSource.Chunks(chunks)).fails<Failure.Refused>()

            store.calls shouldContain ABORT
        }
    }
})

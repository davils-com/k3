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

import com.davils.k3.client.Client
import com.davils.k3.client.objects.Body
import com.davils.k3.client.objects.CopySource
import com.davils.k3.client.objects.ObjectHead
import com.davils.k3.client.uploads.UploadOptions
import com.davils.k3.core.contract.common.Tag
import com.davils.k3.core.failure.Failure
import com.davils.k3.core.model.BucketName
import com.davils.k3.core.model.Metadata
import com.davils.k3.core.model.ObjectKey
import com.davils.k3.core.model.PartNumber
import com.davils.k3.fixture.client.TestClients
import com.davils.k3.fixture.server.Docker
import com.davils.k3.fixture.server.Servers
import com.davils.k3.transfer.checkpoint.Checkpoint
import com.davils.k3.transfer.checkpoint.memoryCheckpoints
import com.davils.kapi.runtime.core.negotiation.MediaType
import com.davils.katalog.core.FileSystem
import com.davils.katalog.core.fileSystem
import com.davils.katalog.core.memory.memory
import com.davils.katalog.core.path.Path
import com.davils.katalog.core.path.Scheme
import com.davils.kore.core.outcome.Outcome
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.withContext
import kotlinx.io.Buffer
import kotlinx.io.bytestring.ByteString
import kotlinx.io.readByteString
import kotlinx.io.write
import java.util.concurrent.CopyOnWriteArrayList

private const val MIB: Int = 1024 * 1024
private const val SMALL: Int = 100
private const val LARGE: Int = 11 * MIB
private const val CHUNKS: Int = 11
private const val BYTE_RANGE: Int = 251
private const val SEED: Int = 7
private const val ORIGIN: String = "origin"

private val MEMORY: Scheme = Scheme.of("memory")
private val smallKey: ObjectKey = ObjectKey.parse("small")
private val largeKey: ObjectKey = ObjectKey.parse("large")
private val copyKey: ObjectKey = ObjectKey.parse("copy")
private val PART: Int = TransferBuilder.MINIMUM_PART_SIZE.toInt()

private fun bytesOf(size: Int, seed: Int = SEED): ByteString =
    ByteString(ByteArray(size) { index -> (index * seed % BYTE_RANGE).toByte() })

private fun memory(text: String): Path = Path.parse("memory://$text")

private fun chunksOf(count: Int, failure: suspend () -> Unit = {}): Flow<ByteString> = flow {
    repeat(count) { index -> emit(bytesOf(size = MIB, seed = index + 1)) }
    failure()
}

private fun TransferBuilder.parted() {
    partSize = TransferBuilder.MINIMUM_PART_SIZE
    multipartThreshold = TransferBuilder.MINIMUM_PART_SIZE
}

private fun <T> Outcome<T, Failure>.value(): T = shouldBeInstanceOf<Outcome.Success<T>>().value

private suspend fun <T> TransferJob<T>.done(): T = await().value()

private suspend fun Client.headOf(bucket: BucketName, key: ObjectKey): ObjectHead {
    val objects = bucket(bucket).objects
    return objects.head(key).value()
}

private suspend fun Transfer.received(bucket: BucketName, key: ObjectKey): ByteString {
    val chunks = CopyOnWriteArrayList<ByteString>()
    download(bucket, key, TransferTarget.Sink { chunk -> chunks += chunk }).done()
    return Buffer().use { buffer ->
        chunks.forEach { chunk -> buffer.write(chunk) }
        buffer.readByteString()
    }
}

private suspend fun withBucket(test: suspend CoroutineScope.(Client, BucketName) -> Unit) {
    TestClients.plain(Servers.plain).use { client ->
        val bucket = TestClients.bucket()
        client.buckets.create(bucket).value()
        val scope = CoroutineScope(currentCoroutineContext())
        scope.test(client, bucket)
    }
}

private suspend fun usingFiles(test: suspend (FileSystem) -> Unit) {
    val files = fileSystem(CoroutineScope(currentCoroutineContext())) { mount(MEMORY) { memory() } }
    try {
        test(files)
    } finally {
        withContext(NonCancellable) { files.close() }
    }
}

class TransferIntegrationTest : FunSpec({
    context("RustFS").config(enabledIf = { Docker.isAvailable }) {
        test("upload in one request and in parts, then download what was uploaded") {
            withBucket { client, bucket ->
                val transfer = transfer(client, this) { parted() }
                val options = UploadOptions(
                    metadata = Metadata.of(mapOf(ORIGIN to "k3")),
                    mediaType = MediaType.parse("image/png"),
                )

                transfer.upload(bucket, smallKey, TransferSource.Bytes(bytesOf(SMALL))).done()
                val large = TransferSource.Bytes(bytesOf(LARGE))
                val job = transfer.upload(bucket = bucket, key = largeKey, source = large, options = options)
                job.done()

                transfer.received(bucket, smallKey) shouldBe bytesOf(SMALL)
                transfer.received(bucket, largeKey) shouldBe bytesOf(LARGE)
                val head = client.headOf(bucket, largeKey)
                head.metadata shouldBe options.metadata
                head.mediaType shouldBe options.mediaType
            }
        }

        test("upload a stream in parts and copy the object in parts with its metadata") {
            withBucket { client, bucket ->
                val transfer = transfer(client, this) { parted() }
                val options = UploadOptions(metadata = Metadata.of(mapOf(ORIGIN to "stream")))
                val source = TransferSource.Chunks(chunksOf(CHUNKS))

                transfer.upload(bucket = bucket, key = largeKey, source = source, options = options).done()
                transfer.copy(CopySource(bucket, largeKey), bucket, copyKey).done()

                val original = transfer.received(bucket, largeKey)
                original.size shouldBe CHUNKS * MIB
                transfer.received(bucket, copyKey) shouldBe original
                client.headOf(bucket, copyKey).metadata shouldBe options.metadata
            }
        }

        test("copy a small object in one request, with the metadata and tags a caller names or none") {
            withBucket { client, bucket ->
                val transfer = transfer(client, this)
                val options = UploadOptions(
                    metadata = Metadata.of(mapOf(ORIGIN to "copy")),
                    tags = listOf(Tag(key = "a", value = "b")),
                )
                val plainKey = ObjectKey.parse("plain")
                transfer.upload(bucket, smallKey, TransferSource.Bytes(bytesOf(SMALL))).done()

                transfer.copy(CopySource(bucket, smallKey), bucket, plainKey).done()
                transfer
                    .copy(source = CopySource(bucket, smallKey), bucket = bucket, key = copyKey, options = options)
                    .done()

                transfer.received(bucket, plainKey) shouldBe bytesOf(SMALL)
                client.headOf(bucket, copyKey).metadata shouldBe options.metadata
            }
        }

        test("abort a multipart upload whose stream fails") {
            withBucket { client, bucket ->
                val uploads = client.bucket(bucket).uploads
                val transfer = transfer(client, CoroutineScope(SupervisorJob())) { parted() }
                val failing = chunksOf(CHUNKS) {
                    uploads.list().first()
                    error("source broke")
                }

                shouldThrow<IllegalStateException> {
                    transfer.upload(bucket, largeKey, TransferSource.Chunks(failing)).await()
                }

                uploads.list().toList() shouldBe emptyList()
            }
        }

        test("resume an upload from its checkpoint and reuse the part S3 holds") {
            withBucket { client, bucket ->
                val content = bytesOf(LARGE)
                val uploads = client.bucket(bucket).uploads
                val upload = uploads.start(largeKey).value()
                val part = Body.Bytes(content.substring(startIndex = 0, endIndex = PART))
                upload.uploadPart(PartNumber.of(1), part).value()
                val checkpoints = memoryCheckpoints()
                val checkpoint = Checkpoint(
                    bucket = bucket,
                    key = largeKey,
                    uploadId = upload.uploadId,
                    size = content.size.toLong(),
                    partSize = TransferBuilder.MINIMUM_PART_SIZE,
                )
                checkpoints.save(checkpoint)
                val transfer = transfer(client, this) {
                    parted()
                    this.checkpoints = checkpoints
                }

                val job = transfer.upload(bucket, largeKey, TransferSource.Bytes(content))

                job.done()
                job.progress.value.transferredBytes shouldBe content.size.toLong()
                checkpoints.load(bucket, largeKey).shouldBeNull()
                transfer.received(bucket, largeKey) shouldBe content
            }
        }

        test("upload a directory and download it again, under a prefix and as a whole") {
            withBucket { client, bucket ->
                usingFiles { files ->
                    files.write(memory("tree/a.txt"), chunksOf(count = 1))
                    files.write(memory("tree/sub/large.bin"), chunksOf(CHUNKS))
                    val transfer = transfer(client, this) { parted() }
                    val expected = DirectoryTransfer(files = 2, bytes = (CHUNKS + 1L) * MIB)

                    transfer.uploadDirectory(TransferDirectory(files, memory("tree")), bucket, "backup/").done()

                    val target = TransferDirectory(files, memory("restore"))
                    val restored = transfer.downloadDirectory(bucket, "backup/", target)
                    val all = transfer.downloadDirectory(bucket, "", TransferDirectory(files, memory("all")))

                    restored.done() shouldBe expected
                    all.done() shouldBe expected
                }
            }
        }

        test("report an object that does not exist") {
            withBucket { client, bucket ->
                val job = transfer(client, this).download(bucket, ObjectKey.parse("none"), TransferTarget.Sink {})

                val failure = job.await().shouldBeInstanceOf<Outcome.Failure<Failure>>()

                failure.failure.shouldBeInstanceOf<Failure.Service>()
            }
        }
    }
})

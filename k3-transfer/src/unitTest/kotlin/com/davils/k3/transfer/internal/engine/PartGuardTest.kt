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
package com.davils.k3.transfer.internal.engine

import com.davils.k3.core.checksum.ChecksumAlgorithm
import com.davils.k3.core.checksum.checksum
import com.davils.k3.core.checksum.compositeChecksum
import com.davils.k3.core.failure.ErrorCode
import com.davils.k3.core.failure.Failure
import com.davils.k3.transfer.TransferBuilder
import com.davils.k3.transfer.TransferSource
import com.davils.k3.transfer.TransferTarget
import com.davils.k3.transfer.fixture.FakeStore
import com.davils.k3.transfer.fixture.PARTS_OF_LARGE
import com.davils.k3.transfer.fixture.SMALL
import com.davils.k3.transfer.fixture.Stored
import com.davils.k3.transfer.fixture.TAG
import com.davils.k3.transfer.fixture.THREE_PARTS
import com.davils.k3.transfer.fixture.UPLOAD
import com.davils.k3.transfer.fixture.bucket
import com.davils.k3.transfer.fixture.bytesOf
import com.davils.k3.transfer.fixture.fails
import com.davils.k3.transfer.fixture.key
import com.davils.k3.transfer.fixture.parted
import com.davils.k3.transfer.fixture.succeeds
import com.davils.k3.transfer.fixture.transferOf
import com.davils.k3.transfer.internal.store.FetchedPiece
import com.davils.k3.transfer.internal.store.UploadTarget
import com.davils.kontinuity.core.Environment
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.ints.shouldBeLessThanOrEqual
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.yield
import kotlinx.io.bytestring.ByteString
import java.util.concurrent.CopyOnWriteArrayList
import kotlin.concurrent.atomics.AtomicInt
import kotlin.concurrent.atomics.ExperimentalAtomicApi
import kotlin.concurrent.atomics.decrementAndFetch
import kotlin.concurrent.atomics.incrementAndFetch

private const val CORRUPTED_ONCE: Int = 2
private const val PARTS_OF_COMPOSITE: Int = 2
private const val JOBS: Int = 3
private const val ONE_PART: Int = 1
private const val BAD_REQUEST: Int = 400
private const val FIRST_PART: String = "upload:1"
private val PART: Int = TransferBuilder.MINIMUM_PART_SIZE.toInt()

private fun guardOf(configure: TransferBuilder.() -> Unit): PartGuard {
    val builder = TransferBuilder()
    builder.configure()
    return PartGuard(name = "guard", configuration = builder.build(), environment = Environment.Default)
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

@OptIn(ExperimentalAtomicApi::class)
private fun FakeStore.corruptedFirst(times: Int) {
    val left = AtomicInt(times)
    pieces = { _, piece ->
        val isCorrupted = left.decrementAndFetch() >= 0
        FetchedPiece(piece.checksums, bytesOf(piece.content.size, seed = 3)).takeIf { isCorrupted } ?: piece
    }
}

@OptIn(ExperimentalAtomicApi::class)
class PartGuardTest : FunSpec({
    context("corrupted parts") {
        test("fetch a part again whose checksum does not match and succeed with the second copy") {
            val store = FakeStore()
            store.composite(bytesOf(THREE_PARTS))
            store.corruptedFirst(1)
            val transfer = transferOf(store, this) { concurrency = 1 }

            transfer.download(bucket, key, TransferTarget.Sink {}).succeeds()

            store.reads.size shouldBe PARTS_OF_COMPOSITE + 1
        }

        test("give up after the attempts and report the mismatch") {
            val store = FakeStore()
            store.composite(bytesOf(THREE_PARTS))
            store.corruptedFirst(TransferBuilder.MAXIMUM_PART_ATTEMPTS)
            val transfer = transferOf(store, this) {
                concurrency = 1
                partAttempts = 2
            }

            transfer.download(bucket, key, TransferTarget.Sink {}).fails<Failure.ChecksumMismatch>()

            store.reads.size shouldBe 2
        }

        test("fetch a range again that arrives short") {
            val store = FakeStore()
            store.store(key.value, bytesOf(SMALL))
            val short = AtomicInt(1)
            store.pieces = { _, piece ->
                val isShort = short.decrementAndFetch() >= 0
                val content = piece.content.substring(startIndex = 0, endIndex = 1)
                FetchedPiece(piece.checksums, content).takeIf { isShort } ?: piece
            }

            val transfer = transferOf(store, this)

            transfer.download(bucket, key, TransferTarget.Sink {}).succeeds()

            store.reads.size shouldBe CORRUPTED_ONCE
        }

        test("send a part again that S3 refused with BadDigest and never repeat another failure") {
            val store = FakeStore()
            val firstPart = AtomicInt(0)
            store.failures[FIRST_PART] = Failure.Service(status = BAD_REQUEST, code = ErrorCode.BadDigest)
            store.beforeUpload = { number ->
                val isRepeated = number == 1 && firstPart.incrementAndFetch() == CORRUPTED_ONCE
                if (isRepeated) store.failures.remove(FIRST_PART)
            }
            val transfer = transferOf(store, this) {
                parted()
                concurrency = 1
            }

            transfer.upload(bucket, key, TransferSource.Bytes(bytesOf(THREE_PARTS))).succeeds()

            store.count(UPLOAD) shouldBe PARTS_OF_LARGE + 1
            store.failures[UPLOAD] = Failure.Refused("down")
            val failing = transfer.upload(bucket, key, TransferSource.Bytes(bytesOf(THREE_PARTS)))
            failing.fails<Failure.Refused>()
            store.count(UPLOAD) shouldBe PARTS_OF_LARGE + CORRUPTED_ONCE
        }

        test("send a single object again whose checksum S3 rejected") {
            val store = FakeStore()
            val guard = guardOf {}
            val attempts = AtomicInt(0)

            val stored = guard.verified {
                val attempt = attempts.incrementAndFetch()
                if (attempt == 1) throw Fault(Failure.Service(status = BAD_REQUEST, code = ErrorCode.BadDigest))
                store.put(UploadTarget(bucket, key), bytesOf(SMALL)).orFault()
            }

            stored.eTag shouldBe TAG
            attempts.load() shouldBe CORRUPTED_ONCE
        }
    }

    context("other failures") {
        test("never repeat a failure that is no corruption") {
            val guard = guardOf {}
            val attempts = CopyOnWriteArrayList<Throwable>()
            val failures = listOf(
                Fault(Failure.Service(status = BAD_REQUEST, code = ErrorCode.InvalidDigest)),
                Fault(Failure.Malformed("broken")),
                IllegalStateException("caller"),
            )

            failures.forEach { failure ->
                val thrown = shouldThrow<RuntimeException> {
                    guard.verified {
                        attempts += failure
                        throw failure
                    }
                }
                thrown shouldBe failure
            }

            attempts shouldBe failures
        }
    }

    context("bulkhead") {
        test("let no more parts travel at once than allowed across every job") {
            val store = FakeStore()
            val running = AtomicInt(0)
            val peaks = CopyOnWriteArrayList<Int>()
            store.beforeUpload = {
                peaks += running.incrementAndFetch()
                delay(1)
                yield()
                running.decrementAndFetch()
            }
            val transfer = transferOf(store, this) {
                parted()
                concurrency = TransferBuilder.MAXIMUM_CONCURRENCY
                maxConcurrentParts = 2
            }

            val jobs = List(JOBS) { transfer.upload(bucket, key, TransferSource.Bytes(bytesOf(THREE_PARTS))) }

            jobs.forEach { job -> job.succeeds() }
            peaks.max() shouldBeLessThanOrEqual 2
        }

        test("reject a request that waited longer than an hour for its turn") {
            runTest {
                val guard = guardOf { maxConcurrentParts = ONE_PART }
                val holding = CompletableDeferred<Unit>()
                val held = launch { guard.held { holding.await() } }
                yield()

                val refused = shouldThrow<Fault> { guard.held { } }

                refused.failure.shouldBeInstanceOf<Failure.Rejected>().kind shouldBe PartGuard.SATURATED
                holding.complete(Unit)
                held.join()
                listOf(async { guard.held { 1 } }).awaitAll() shouldBe listOf(1)
            }
        }
    }
})

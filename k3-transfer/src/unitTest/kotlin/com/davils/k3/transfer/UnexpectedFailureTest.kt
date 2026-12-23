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
import com.davils.k3.core.failure.ErrorCode
import com.davils.k3.core.failure.Failure
import com.davils.k3.core.model.ObjectKey
import com.davils.k3.transfer.fixture.FailingLogger
import com.davils.k3.transfer.fixture.FakeStore
import com.davils.k3.transfer.fixture.RecordingFailures
import com.davils.k3.transfer.fixture.RecordingLogger
import com.davils.k3.transfer.fixture.SMALL
import com.davils.k3.transfer.fixture.broken
import com.davils.k3.transfer.fixture.bucket
import com.davils.k3.transfer.fixture.bytesOf
import com.davils.k3.transfer.fixture.fails
import com.davils.k3.transfer.fixture.key
import com.davils.k3.transfer.fixture.memory
import com.davils.k3.transfer.fixture.succeeds
import com.davils.k3.transfer.fixture.supervised
import com.davils.k3.transfer.fixture.transferOf
import com.davils.k3.transfer.fixture.usingFiles
import com.davils.k3.transfer.internal.engine.Fault
import com.davils.katalog.core.FileSystem
import com.davils.knot.failure.FailureOrigin
import com.davils.kore.kheck.LogLevel
import com.davils.kore.kheck.record.LogValue
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import io.kotest.matchers.string.shouldNotContain
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withTimeout
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

private const val DEFECT: String = "the code of the caller broke"
private const val NAME: String = "test.transfer"
private val DRAIN: Duration = 5.seconds
private const val SERVER_TEXT: String = "a text of the server"

private fun brokenStore(): FakeStore {
    val store = FakeStore()
    store.store(key.value, bytesOf(SMALL))
    store.heads = { error(DEFECT) }
    store.pieces = { _, _ -> error(DEFECT) }
    return store
}

private fun startsOf(transfer: Transfer, files: FileSystem): Map<String, () -> TransferJob<*>> {
    val directory = TransferDirectory(files, memory("out"))
    val stream = TransferSource.Chunks(flow { error(DEFECT) })
    return mapOf(
        "s3-upload" to { transfer.upload(bucket, key, stream) },
        "s3-download" to { transfer.download(bucket, key, TransferTarget.Sink {}) },
        "s3-copy" to { transfer.copy(CopySource(bucket, key), bucket, ObjectKey.parse("copy.bin")) },
        "s3-download-directory" to { transfer.downloadDirectory(bucket, prefix = "", target = directory) },
    )
}

class UnexpectedFailureTest : FunSpec({
    context("the failure handler") {
        test("receives an exception of every operation with its origin, even when nobody awaits the job") {
            usingFiles { files ->
                val scope = supervised()
                RecordingFailures(scope).use { failures ->
                    val transfer = transferOf(brokenStore(), scope) { this.failures = failures.handler }

                    val starts = startsOf(transfer, files)
                    starts.forEach { (kind, start) ->
                        val before = failures.seen()
                        val job = start()
                        shouldThrow<IllegalStateException> { job.await() }.message shouldBe DEFECT

                        val added = (failures.seen() - before.toSet()).single()
                        added.origin shouldBe FailureOrigin.Component(kind = kind, name = NAME)
                        added.cause.message shouldBe DEFECT
                    }
                }
                scope.cancel()
            }
        }

        test("receives an exception of a job that is dropped") {
            val scope = supervised()
            val store = FakeStore()
            store.store(key.value, bytesOf(SMALL))
            RecordingFailures(scope).use { failures ->
                val transfer = transferOf(store, scope) { this.failures = failures.handler }

                transfer.download(bucket, key, TransferTarget.Sink { error(DEFECT) })
                transfer.drain(DRAIN) shouldBe true

                val seen = failures.seen().single()
                seen.cause.message shouldBe DEFECT
            }
            scope.cancel()
        }

        test("receives a cancellation that does not belong to the transfer") {
            val scope = supervised()
            val store = FakeStore()
            store.store(key.value, bytesOf(SMALL))
            RecordingFailures(scope).use { failures ->
                val transfer = transferOf(store, scope) { this.failures = failures.handler }
                val sink = TransferTarget.Sink { withTimeout(1.milliseconds) { awaitCancellation() } }

                val job = transfer.download(bucket, key, sink)

                val thrown = shouldThrow<IllegalStateException> { job.await() }
                val causes = generateSequence<Throwable>(thrown) { found -> found.cause }
                causes.any { found -> found is TimeoutCancellationException } shouldBe true
                val seen = failures.seen().single()
                seen.origin.kind shouldBe "s3-download"
            }
            scope.cancel()
        }

        test("never receives a failure that is a value or the cancellation of a transfer") {
            val scope = supervised()
            val store = FakeStore()
            store.store(key.value, bytesOf(SMALL))
            store.failures["put"] = broken
            val logger = RecordingLogger()
            RecordingFailures(scope).use { failures ->
                val transfer = transferOf(store, scope) {
                    this.failures = failures.handler
                    this.logger = logger
                }
                val reached = CompletableDeferred<Unit>()
                val sink = TransferTarget.Sink {
                    reached.complete(Unit)
                    awaitCancellation()
                }

                transfer.upload(bucket, key, TransferSource.Bytes(bytesOf(SMALL))).fails<Failure.Refused>()
                val cancelled = transfer.download(bucket, key, sink)
                reached.await()
                cancelled.cancel()
                cancelled.fails<Failure.Refused>()

                failures.seen().shouldBeEmpty()
                logger.levels.none { level -> level == LogLevel.Error } shouldBe true
            }
            scope.cancel()
        }

        test("is optional and is shown in the configuration only by its presence") {
            val scope = supervised()
            RecordingFailures(scope).use { failures ->
                val without = transferOf(FakeStore(), scope).configuration
                val with = transferOf(FakeStore(), scope) { this.failures = failures.handler }.configuration

                without.failures shouldBe null
                without.toString() shouldContain "failures=false"
                with.failures shouldBe failures.handler
                with.toString() shouldContain "failures=true"
            }
            scope.cancel()
        }
    }

    context("the log") {
        test("writes an exception as an error with its cause and names neither the bucket nor the key") {
            val scope = supervised()
            val store = FakeStore()
            store.store(key.value, bytesOf(SMALL))
            val logger = RecordingLogger()
            val transfer = transferOf(store, scope) { this.logger = logger }

            val job = transfer.download(bucket, key, TransferTarget.Sink { error(DEFECT) })
            shouldThrow<IllegalStateException> { job.await() }

            logger.levels shouldBe listOf(LogLevel.Error)
            val event = logger.events.single()
            event.message shouldBe "a transfer failed unexpectedly"
            event.cause?.message shouldBe DEFECT
            event.fields shouldBe mapOf("operation" to LogValue.Text("download"))
            event.toString() shouldNotContain bucket.value
            event.toString() shouldNotContain key.value
            scope.cancel()
        }

        test("never fails a transfer when the logger throws") {
            val logger = FailingLogger()
            val transfer = transferOf(FakeStore(), this) { this.logger = logger }

            transfer.upload(bucket, key, TransferSource.Bytes(bytesOf(SMALL))).succeeds()

            logger.calls shouldBe 1
        }

        test("carries no text of S3 in an exception of the engine") {
            val failure = Failure.Service(status = 500, code = ErrorCode.InternalError, detail = SERVER_TEXT)

            Fault(failure).message shouldBe "Service"
        }
    }
})

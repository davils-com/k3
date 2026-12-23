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

import com.davils.k3.auth.credentials.Credentials
import com.davils.k3.auth.credentials.staticCredentials
import com.davils.k3.client.ViolationCodes
import com.davils.k3.client.client
import com.davils.k3.core.endpoint.Endpoint
import com.davils.k3.core.failure.Failure
import com.davils.k3.transfer.checkpoint.memoryCheckpoints
import com.davils.k3.transfer.fixture.FakeStore
import com.davils.k3.transfer.fixture.RecordingLogger
import com.davils.k3.transfer.fixture.TINY
import com.davils.k3.transfer.fixture.bucket
import com.davils.k3.transfer.fixture.bytesOf
import com.davils.k3.transfer.fixture.fails
import com.davils.k3.transfer.fixture.failsWith
import com.davils.k3.transfer.fixture.key
import com.davils.k3.transfer.fixture.memory
import com.davils.k3.transfer.fixture.succeeds
import com.davils.k3.transfer.fixture.success
import com.davils.k3.transfer.fixture.supervised
import com.davils.k3.transfer.fixture.transferOf
import com.davils.k3.transfer.fixture.usingFiles
import com.davils.knot.shutdown.shutdown
import com.davils.kollect.core.meterRegistry
import com.davils.konfetti.core.eventBus
import com.davils.kore.core.validation.report.ValidationException
import com.davils.krypt.core.SecretText
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldContain
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import io.kotest.matchers.string.shouldContain
import io.kotest.matchers.string.shouldNotContain
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.cancel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.io.bytestring.ByteString
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

private const val INVALID_VALUES: Int = 6
private const val SECRET: String = "secret"

private fun fresh(): TransferProgress =
    TransferProgress(transferredBytes = 0, totalBytes = null, completedParts = 0, totalParts = null, isDone = false)

class TransferTest : FunSpec({
    context("configuration") {
        test("start from safe defaults") {
            val configuration = transferOf(FakeStore(), this).configuration

            configuration.partSize shouldBe TransferBuilder.DEFAULT_PART_SIZE
            configuration.multipartThreshold shouldBe TransferBuilder.DEFAULT_PART_SIZE
            configuration.concurrency shouldBe TransferBuilder.DEFAULT_CONCURRENCY
            configuration.maxDirectoryFiles shouldBe TransferBuilder.DEFAULT_MAX_DIRECTORY_FILES
            configuration.checkpoints shouldBe null
            configuration.toString() shouldBe "TransferConfiguration(partSize=8388608, multipartThreshold=8388608, " +
                "concurrency=4, maxDirectoryFiles=100000, maxConcurrentParts=16, partAttempts=3, checkpoints=false, " +
                "failures=false)"
            configuration.maxConcurrentParts shouldBe TransferBuilder.DEFAULT_MAX_CONCURRENT_PARTS
            configuration.partAttempts shouldBe TransferBuilder.DEFAULT_PART_ATTEMPTS
        }

        test("report every value outside its limits at once") {
            val failure = shouldThrow<ValidationException> {
                transferOf(FakeStore(), this) {
                    partSize = TransferBuilder.MINIMUM_PART_SIZE - 1
                    multipartThreshold = 0
                    concurrency = TransferBuilder.MAXIMUM_CONCURRENCY + 1
                    maxDirectoryFiles = 0
                    maxConcurrentParts = TransferBuilder.MAXIMUM_CONCURRENT_PARTS + 1
                    partAttempts = TransferBuilder.MAXIMUM_PART_ATTEMPTS + 1
                }
            }

            failure.report.violations
                .map { violation -> violation.code }
                .toSet() shouldBe setOf(
                ViolationCodes.INVALID_SIZE,
            )
            failure.report.violations.size shouldBe INVALID_VALUES
        }

        test("accept the values at their limits and keep a checkpoint store and a logger") {
            val checkpoints = memoryCheckpoints()
            val logger = RecordingLogger()
            val configuration = transferOf(FakeStore(), this) {
                partSize = TransferBuilder.MAXIMUM_PART_SIZE
                multipartThreshold = TransferBuilder.MAXIMUM_PART_SIZE
                concurrency = TransferBuilder.MAXIMUM_CONCURRENCY
                maxDirectoryFiles = 1
                maxConcurrentParts = TransferBuilder.MAXIMUM_CONCURRENT_PARTS
                partAttempts = TransferBuilder.MAXIMUM_PART_ATTEMPTS
                this.checkpoints = checkpoints
                this.logger = logger
            }.configuration

            configuration.checkpoints shouldBe checkpoints
            configuration.toString() shouldContain "checkpoints=true"
            configuration.logger shouldBe logger
            shouldThrow<ValidationException> {
                transferOf(FakeStore(), this) { partSize = TransferBuilder.MAXIMUM_PART_SIZE + 1 }
            }
            shouldThrow<ValidationException> {
                transferOf(FakeStore(), this) { multipartThreshold = TransferBuilder.MAXIMUM_PART_SIZE + 1 }
            }
            configuration.maxConcurrentParts shouldBe TransferBuilder.MAXIMUM_CONCURRENT_PARTS
            configuration.partAttempts shouldBe TransferBuilder.MAXIMUM_PART_ATTEMPTS
            shouldThrow<ValidationException> { transferOf(FakeStore(), this) { concurrency = 0 } }
            shouldThrow<ValidationException> { transferOf(FakeStore(), this) { maxConcurrentParts = 0 } }
            shouldThrow<ValidationException> { transferOf(FakeStore(), this) { partAttempts = 0 } }
        }

        test("create a transfer through a client") {
            val found = Credentials.ofOrNull(
                accessKeyId = "AKIAIOSFODNN7EXAMPLE",
                secretAccessKey = SecretText.of("example"),
            )
            val credentials = found.shouldNotBeNull()
            val client = client {
                endpoint = Endpoint.parse("http://localhost:9000")
                isPlainHttpAllowed = true
                this.credentials = staticCredentials(credentials)
            }
            client.use {
                val transfer = transfer(client, this) { concurrency = 2 }
                transfer(client, this).configuration.concurrency shouldBe TransferBuilder.DEFAULT_CONCURRENCY

                transfer.configuration.concurrency shouldBe 2
                transfer.toString() shouldContain "concurrency=2"
            }
        }

        test("hand the meters and the events of the client to the resilience of a transfer") {
            val found = Credentials.ofOrNull(
                accessKeyId = "AKIAIOSFODNN7EXAMPLE",
                secretAccessKey = SecretText.of("example"),
            )
            val owner = supervised()
            val client = client {
                endpoint = Endpoint.parse("http://localhost:9000")
                isPlainHttpAllowed = true
                credentials = staticCredentials(found.shouldNotBeNull())
                meters = meterRegistry()
                events = eventBus(owner)
            }
            client.use {
                val transfer = transfer(client, this) { maxConcurrentParts = 2 }

                transfer.configuration.maxConcurrentParts shouldBe 2
            }
            owner.cancel()
        }
    }

    context("jobs") {
        test("log every finished transfer with its outcome") {
            val logger = RecordingLogger()
            val store = FakeStore()
            store.failures["put"] = Failure.Refused("no")
            val transfer = transferOf(store, this) { this.logger = logger }

            transfer.upload(bucket, key, TransferSource.Bytes(bytesOf(1))).fails<Failure.Refused>()
            store.failures.clear()
            transfer.upload(bucket, key, TransferSource.Bytes(bytesOf(1))).succeeds()

            logger.messages shouldBe listOf("a transfer finished", "a transfer finished")
        }

        test("report a cancelled transfer as refused and mark it done") {
            val gate = CompletableDeferred<Unit>()
            val store = FakeStore()
            store.store(key.value, bytesOf(TINY))
            val job = transferOf(store, this).download(bucket, key, TransferTarget.Sink { gate.await() })

            job.cancel()

            job.await().failsWith<Failure.Refused>()
            job.progress.value.isDone shouldBe true
            job.toString() shouldContain "isDone=true"
        }

        test("rethrow an exception of a sink") {
            val store = FakeStore()
            store.store(key.value, bytesOf(TINY))
            val job = transferOf(store, supervised()).download(bucket, key, TransferTarget.Sink { error("sink broke") })

            shouldThrow<IllegalStateException> { job.await() }.message shouldBe "sink broke"
        }

        test("drain the running transfers and refuse new ones") {
            val gate = CompletableDeferred<Unit>()
            val store = FakeStore()
            store.store(key.value, bytesOf(TINY))
            val transfer = transferOf(store, this)
            val running = transfer.download(bucket, key, TransferTarget.Sink { gate.await() })

            transfer.drain(10.milliseconds) shouldBe false
            transfer.upload(bucket, key, TransferSource.Chunks(emptyFlow())).fails<Failure.Rejected>()
            gate.complete(Unit)
            running.await().success()
            transfer.drain(1.seconds) shouldBe true
        }

        test("drain a transfer in a coordinated shutdown and refuse a timeout that is negative or infinite") {
            val transfer = transferOf(FakeStore(), this)
            coroutineScope {
                val report = shutdown(this) { transfers(transfer, drainTimeout = 1.seconds) }.initiate()

                report.isClean shouldBe true
                report.tasks.map { task -> task.name.value } shouldBe listOf("k3-transfer-drain")
                shutdown(this) { transfers(transfer) }.initiate().isClean shouldBe true
                shouldThrow<IllegalArgumentException> { shutdown(this) { transfers(transfer, (-1).seconds) } }
                shouldThrow<IllegalArgumentException> { shutdown(this) { transfers(transfer, Duration.INFINITE) } }
            }
        }
    }

    context("values") {
        test("compare sources, targets, directories and results by value and describe them without content") {
            usingFiles { files ->
                val sink = TransferTarget.Sink {}
                val chunks = emptyFlow<ByteString>()
                val equal = listOf(
                    TransferSource.Bytes(bytesOf(2)) to TransferSource.Bytes(bytesOf(2)),
                    TransferSource.Chunks(chunks) to TransferSource.Chunks(chunks),
                    TransferSource.File(files, memory("a")) to TransferSource.File(files, memory("a")),
                    TransferTarget.File(files, memory("a")) to TransferTarget.File(files, memory("a")),
                    sink to TransferTarget.Sink(sink.consume),
                    TransferDirectory(files, memory("a")) to TransferDirectory(files, memory("a")),
                    DirectoryTransfer(files = 1, bytes = 2) to DirectoryTransfer(files = 1, bytes = 2),
                    fresh() to fresh(),
                )
                equal.forEach { (left, right) ->
                    left shouldBe right
                    left.hashCode() shouldBe right.hashCode()
                    left shouldNotBe Any()
                }
                val described = listOf(
                    TransferSource.Bytes(bytesOf(2)).toString(),
                    TransferSource.Chunks(chunks).toString(),
                    TransferSource.File(files, memory(SECRET)).toString(),
                    TransferTarget.File(files, memory(SECRET)).toString(),
                    sink.toString(),
                    TransferDirectory(files, memory(SECRET)).toString(),
                    DirectoryTransfer(files = 1, bytes = 2).toString(),
                    fresh().toString(),
                )
                described shouldContain "TransferSource.Bytes(size=2)"
                described shouldContain "DirectoryTransfer(files=1, bytes=2)"
                described shouldContain "TransferProgress(transferredBytes=0, totalBytes=null, completedParts=0, " +
                    "totalParts=null, isDone=false)"
                described.forEach { text -> text shouldNotContain SECRET }
            }
        }
    }
})

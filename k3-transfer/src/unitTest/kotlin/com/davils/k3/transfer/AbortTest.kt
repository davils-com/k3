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
import com.davils.k3.transfer.fixture.ABORT
import com.davils.k3.transfer.fixture.FailingLogger
import com.davils.k3.transfer.fixture.FakeStore
import com.davils.k3.transfer.fixture.RecordingLogger
import com.davils.k3.transfer.fixture.THREE_PARTS
import com.davils.k3.transfer.fixture.UPLOAD
import com.davils.k3.transfer.fixture.broken
import com.davils.k3.transfer.fixture.bucket
import com.davils.k3.transfer.fixture.bytesOf
import com.davils.k3.transfer.fixture.fails
import com.davils.k3.transfer.fixture.key
import com.davils.k3.transfer.fixture.parted
import com.davils.k3.transfer.fixture.transferOf
import com.davils.kore.kheck.LogLevel
import com.davils.kore.kheck.record.LogEvent
import com.davils.kore.kheck.record.LogValue
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldNotContain
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldNotContain

private const val MESSAGE: String = "a multipart upload was not aborted; its parts stay in S3 until it is"
private const val FORBIDDEN: Int = 403
private const val NOT_FOUND: Int = 404
private const val SERVER_TEXT: String = "a text of the server"

private val denied: Failure =
    Failure.Service(status = FORBIDDEN, code = ErrorCode.AccessDenied, detail = SERVER_TEXT)

private fun fieldsOf(operation: String, failure: String): Map<String, LogValue> =
    mapOf("operation" to LogValue.Text(operation), "failure" to LogValue.Text(failure))

private fun failingStore(abort: Failure? = null): FakeStore {
    val store = FakeStore()
    store.store(key.value, bytesOf(THREE_PARTS))
    store.failures[UPLOAD] = broken
    store.failures["copyPart"] = broken
    abort?.let { failure -> store.failures[ABORT] = failure }
    return store
}

private fun RecordingLogger.warned(): LogEvent {
    val index = levels.indexOf(LogLevel.Warn)
    return events[index]
}

class AbortTest : FunSpec({
    test("warn about an upload that S3 did not abort, without the text of S3, and keep the first failure") {
        val logger = RecordingLogger()
        val transfer = transferOf(failingStore(denied), this) {
            parted()
            this.logger = logger
        }

        val job = transfer.upload(bucket, key, TransferSource.Bytes(bytesOf(THREE_PARTS)))
        job.fails<Failure.Refused>() shouldBe broken

        val event = logger.warned()
        event.message shouldBe MESSAGE
        val status = LogValue.Integer(FORBIDDEN.toLong())
        event.fields shouldBe fieldsOf(operation = UPLOAD, failure = "Service") + ("status" to status)
        event.toString() shouldNotContain SERVER_TEXT
        event.toString() shouldNotContain key.value
    }

    test("warn about a copy that was not aborted") {
        val logger = RecordingLogger()
        val transfer = transferOf(failingStore(Failure.Closed), this) {
            parted()
            this.logger = logger
        }

        transfer.copy(CopySource(bucket, key), bucket, ObjectKey.parse("copy.bin")).fails<Failure.Refused>()

        logger.warned().message shouldBe MESSAGE
        logger.warned().fields shouldBe fieldsOf(operation = "copy", failure = "Closed")
    }

    test("warn when aborting throws and keep the first failure") {
        val logger = RecordingLogger()
        val store = failingStore()
        store.beforeAbort = { error("the connection is gone") }
        val transfer = transferOf(store, this) {
            parted()
            this.logger = logger
        }

        val job = transfer.upload(bucket, key, TransferSource.Bytes(bytesOf(THREE_PARTS)))
        job.fails<Failure.Refused>() shouldBe broken

        logger.warned().fields shouldBe fieldsOf(operation = UPLOAD, failure = "IllegalStateException")
    }

    test("stay quiet when the upload was aborted or is gone already") {
        val gone = Failure.Service(status = NOT_FOUND, code = ErrorCode.NoSuchUpload)
        listOf(null, gone).forEach { abort ->
            val logger = RecordingLogger()
            val transfer = transferOf(failingStore(abort), this) {
                parted()
                this.logger = logger
            }

            transfer.upload(bucket, key, TransferSource.Bytes(bytesOf(THREE_PARTS))).fails<Failure.Refused>()

            logger.messages shouldNotContain MESSAGE
        }
    }

    test("keep the failure of the transfer when the logger throws") {
        val logger = FailingLogger()
        val transfer = transferOf(failingStore(denied), this) {
            parted()
            this.logger = logger
        }

        val job = transfer.upload(bucket, key, TransferSource.Bytes(bytesOf(THREE_PARTS)))

        job.fails<Failure.Refused>() shouldBe broken
    }
})

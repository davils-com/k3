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

package com.davils.k3.client.objects

import com.davils.k3.client.fixture.EventFrames
import com.davils.k3.client.fixture.S3Mock
import com.davils.k3.client.fixture.bucketName
import com.davils.k3.client.fixture.failsWith
import com.davils.k3.client.fixture.mockClient
import com.davils.k3.client.fixture.success
import com.davils.k3.client.fixture.xmlOf
import com.davils.k3.client.internal.select.EventMessages
import com.davils.k3.client.internal.select.EventStream
import com.davils.k3.client.internal.select.SelectEvents
import com.davils.k3.core.contract.select.InputSerialization
import com.davils.k3.core.contract.select.OutputSerialization
import com.davils.k3.core.contract.select.SelectProgress
import com.davils.k3.core.contract.select.SelectRequest
import com.davils.k3.core.contract.select.SelectStats
import com.davils.k3.core.failure.ErrorCode
import com.davils.k3.core.failure.Failure
import com.davils.k3.core.failure.FailureException
import com.davils.k3.core.model.ObjectKey
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import io.kotest.matchers.string.shouldContain
import io.kotest.matchers.types.shouldBeInstanceOf
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.toList
import kotlinx.io.bytestring.ByteString
import kotlinx.io.bytestring.encodeToByteString

private const val SCANNED: Long = 100
private const val PROCESSED: Long = 90
private const val RETURNED: Long = 10
private const val SPLIT: Int = 7
private const val TOO_MANY_HEADERS: Int = 65
private const val NUMBER_TYPE: Byte = 3
private const val PRELUDE_CRC: Int = 9
private const val LIE: Int = 1_000
private const val HUGE: Byte = 0x7f
private const val SMALLEST: Int = 16
private const val MESSAGE_TYPE: String = ":message-type"
private const val EVENT_TYPE: String = ":event-type"
private const val RECORDS: String = "Records"

private val key = ObjectKey.parse("data/rows.csv")
private val request = SelectRequest(
    expression = "SELECT * FROM S3Object",
    expressionType = "SQL",
    inputSerialization = InputSerialization(),
    outputSerialization = OutputSerialization(),
)
private val stats = SelectStats(bytesScanned = SCANNED, bytesProcessed = PROCESSED, bytesReturned = RETURNED)
private val progress = SelectProgress(bytesScanned = SCANNED, bytesProcessed = PROCESSED, bytesReturned = RETURNED)

private suspend fun eventsOf(vararg frames: ByteArray): List<SelectEvent> {
    val bytes = frames.fold(ByteArray(0)) { all, frame -> all + frame }
    return SelectEvents.of(flowOf(ByteString(bytes))).toList()
}

private suspend fun failureOf(vararg frames: ByteArray): Failure =
    shouldThrow<FailureException> { eventsOf(*frames) }.failure

class SelectTest : FunSpec({
    test("streams the events of a selection to the consumer") {
        val mock = S3Mock()
        val bucket = mockClient(mock).bucket(bucketName)
        val stream = EventFrames.event(RECORDS, "a,b\n".encodeToByteArray()) +
            EventFrames.event("Progress", xmlOf(SelectProgress.serializer(), progress).encodeToByteArray()) +
            EventFrames.event("Stats", xmlOf(SelectStats.serializer(), stats).encodeToByteArray()) +
            EventFrames.event("Cont") +
            EventFrames.event("End")
        mock.replyBytes(body = stream)
        val events = bucket.storage.select(key, request) { flow -> flow.toList() }.success()
        events shouldContainExactly listOf(
            SelectEvent.Records("a,b\n".encodeToByteString()),
            SelectEvent.Progress(progress),
            SelectEvent.Stats(stats),
            SelectEvent.Continuation,
            SelectEvent.End,
        )
        mock.last.method shouldBe "POST"
        mock.last.query shouldBe "select=&select-type=2"
        mock.last.text shouldContain "SELECT * FROM S3Object"
    }

    test("ends with the failure an error event reports") {
        val mock = S3Mock()
        val bucket = mockClient(mock).bucket(bucketName)
        mock.replyBytes(body = EventFrames.error(code = "InvalidQuery", message = "bad sql"))
        val failure = bucket.storage.select(key, request) { flow -> flow.toList() }.failsWith<Failure.Service>()
        failure.code shouldBe ErrorCode.parseOrNull("InvalidQuery")
        failure.detail shouldBe "bad sql"
    }

    test("joins messages split across chunks") {
        val frame = EventFrames.event(RECORDS, "row".encodeToByteArray())
        val head = frame.copyOfRange(fromIndex = 0, toIndex = SPLIT)
        val tail = frame.copyOfRange(fromIndex = SPLIT, toIndex = frame.size)
        val messages = EventStream.messages(flowOf(ByteString(head), ByteString(tail))).toList()
        messages.single().payload shouldBe "row".encodeToByteString()
    }

    test("skips messages without or with an unknown event type") {
        val untyped = EventFrames.frame(mapOf(MESSAGE_TYPE to "event"))
        eventsOf(untyped, EventFrames.event("Unknown"), EventFrames.event("End")) shouldBe listOf(SelectEvent.End)
    }

    test("refuses a selection that ends between two events without its end event") {
        val records = EventFrames.event(RECORDS, "row".encodeToByteArray())
        failureOf(records).shouldBeInstanceOf<Failure.Malformed>()
        failureOf().shouldBeInstanceOf<Failure.Malformed>()
        eventsOf(records, EventFrames.event("End")).last() shouldBe SelectEvent.End
    }

    test("refuses damaged, truncated and implausible streams") {
        val frame = EventFrames.event("End")
        val damaged = frame.copyOf().also { bytes -> bytes[bytes.size - 1] = (bytes[bytes.size - 1] + 1).toByte() }
        failureOf(damaged).shouldBeInstanceOf<Failure.Malformed>()
        failureOf(frame.copyOfRange(fromIndex = 0, toIndex = frame.size - 1)).shouldBeInstanceOf<Failure.Malformed>()
        failureOf(byteArrayOf(0, 0, 0, 1)).shouldBeInstanceOf<Failure.Malformed>()
        val numeric = EventFrames.frame(mapOf(EVENT_TYPE to "End"), headerType = NUMBER_TYPE)
        failureOf(numeric).shouldBeInstanceOf<Failure.Malformed>()
        val crowded = EventFrames.frame((1..TOO_MANY_HEADERS).associate { index -> "h$index" to "v" })
        failureOf(crowded).shouldBeInstanceOf<Failure.Malformed>()
        failureOf(EventFrames.event("Stats", "<nope".encodeToByteArray())).shouldBeInstanceOf<Failure.Malformed>()
        EventMessages.SMALLEST shouldBe SMALLEST
        val preludeDamaged = frame.copyOf().also { bytes -> bytes[PRELUDE_CRC] = (bytes[PRELUDE_CRC] + 1).toByte() }
        failureOf(preludeDamaged).shouldBeInstanceOf<Failure.Malformed>()
        failureOf(
            EventFrames.frame(mapOf(EVENT_TYPE to "End"), headersLength = LIE),
        ).shouldBeInstanceOf<Failure.Malformed>()
        failureOf(byteArrayOf(HUGE, 0, 0, 0)).shouldBeInstanceOf<Failure.Malformed>()
    }

    test("an error event without a readable code is an internal error") {
        val failure = failureOf(EventFrames.frame(mapOf(MESSAGE_TYPE to "error")))
        failure.shouldBeInstanceOf<Failure.Service>().code shouldBe ErrorCode.InternalError
        val unreadable = failureOf(EventFrames.frame(mapOf(MESSAGE_TYPE to "error", ":error-code" to "no code!")))
        unreadable.shouldBeInstanceOf<Failure.Service>().code shouldBe ErrorCode.InternalError
    }

    test("compares and describes events") {
        val records = SelectEvent.Records("x".encodeToByteString())
        records shouldBe SelectEvent.Records("x".encodeToByteString())
        records.hashCode() shouldBe SelectEvent.Records("x".encodeToByteString()).hashCode()
        records shouldNotBe SelectEvent.End
        records.toString() shouldBe "SelectEvent.Records(size=1)"
        SelectEvent.Stats(stats).hashCode() shouldBe stats.hashCode()
        SelectEvent.Stats(stats) shouldNotBe SelectEvent.End
        SelectEvent.Stats(stats).toString() shouldContain "SelectEvent.Stats"
        SelectEvent.Progress(progress).hashCode() shouldBe progress.hashCode()
        SelectEvent.Progress(progress) shouldNotBe SelectEvent.End
        SelectEvent.Progress(progress).toString() shouldContain "SelectEvent.Progress"
        SelectEvent.Continuation.toString() shouldBe "SelectEvent.Continuation"
        SelectEvent.End.toString() shouldBe "SelectEvent.End"
        val messages = EventStream.messages(flowOf(ByteString(EventFrames.event("End")))).toList()
        messages.single().toString() shouldContain EVENT_TYPE
    }
})

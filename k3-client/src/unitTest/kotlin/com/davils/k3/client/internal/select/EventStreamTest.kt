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

package com.davils.k3.client.internal.select

import com.davils.k3.client.fixture.EventFrames
import com.davils.k3.core.failure.Failure
import com.davils.k3.core.failure.FailureException
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import io.kotest.property.Arb
import io.kotest.property.arbitrary.Codepoint
import io.kotest.property.arbitrary.ascii
import io.kotest.property.arbitrary.az
import io.kotest.property.arbitrary.byte
import io.kotest.property.arbitrary.byteArray
import io.kotest.property.arbitrary.int
import io.kotest.property.arbitrary.list
import io.kotest.property.arbitrary.map
import io.kotest.property.arbitrary.string
import io.kotest.property.checkAll
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.asFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.toList
import kotlinx.io.bytestring.ByteString
import java.nio.ByteBuffer

private const val MAX_NAME: Int = 24
private const val MAX_VALUE: Int = 96
private const val MAX_HEADERS: Int = 8
private const val MAX_PAYLOAD: Int = 512
private const val MAX_GARBAGE: Int = 256
private const val MAX_CHUNK: Int = 64
private const val MAX_MESSAGES: Int = 4
private const val ALLOWED_HEADERS: Int = 64
private const val BIT: Int = 1
private const val LYING_LENGTH: Byte = 0x7f
private const val NAME: Byte = 0x61
private const val STRING_TYPE: Byte = 7

private val names: Arb<String> = Arb.string(1..MAX_NAME, Codepoint.az())
private val values: Arb<String> = Arb.string(0..MAX_VALUE, Codepoint.ascii())
private val headerMaps: Arb<Map<String, String>> = Arb.map(
    keyArb = names,
    valueArb = values,
    minSize = 0,
    maxSize = MAX_HEADERS,
)
private val payloads: Arb<ByteArray> = Arb.byteArray(Arb.int(0..MAX_PAYLOAD), Arb.byte())
private val garbage: Arb<ByteArray> = Arb.byteArray(Arb.int(0..MAX_GARBAGE), Arb.byte())
private val chunkSizes: Arb<List<Int>> = Arb.list(Arb.int(1..MAX_CHUNK), 1..MAX_CHUNK)

private fun split(bytes: ByteArray, sizes: List<Int>): Flow<ByteString> {
    val chunks = mutableListOf<ByteString>()
    var offset = 0
    var index = 0
    while (offset < bytes.size) {
        val end = minOf(a = bytes.size, b = offset + sizes[index % sizes.size])
        chunks += ByteString(bytes.copyOfRange(fromIndex = offset, toIndex = end))
        offset = end
        index += 1
    }
    return chunks.asFlow()
}

private suspend fun messagesOf(bytes: ByteArray): List<EventMessage> =
    EventStream.messages(flowOf(ByteString(bytes))).toList()

private suspend fun isMalformedOrRead(bytes: ByteArray): Boolean = try {
    messagesOf(bytes)
    true
} catch (failure: FailureException) {
    failure.failure is Failure.Malformed
}

private suspend fun malformedOf(bytes: ByteArray): Failure =
    shouldThrow<FailureException> { messagesOf(bytes) }.failure.shouldBeInstanceOf<Failure.Malformed>()

class EventStreamTest : FunSpec({
    context("well-formed messages") {
        test("read every header and payload back however the stream is split into chunks") {
            checkAll(Arb.list(headerMaps, 1..MAX_MESSAGES), payloads, chunkSizes) { headers, payload, sizes ->
                val frames = headers.map { map -> EventFrames.frame(map, payload) }
                val stream = frames.fold(ByteArray(0)) { all, frame -> all + frame }

                val messages = EventStream.messages(split(stream, sizes)).toList()

                messages shouldHaveSize headers.size
                messages.zip(headers).forEach { (message, map) ->
                    map.forEach { (name, value) -> message.header(name) shouldBe value }
                    message.payload shouldBe ByteString(payload)
                }
            }
        }

        test("accept a message at the most headers allowed") {
            val headers = (1..ALLOWED_HEADERS).associate { index -> "h$index" to "v" }

            val read = messagesOf(EventFrames.frame(headers))

            read.single().header("h$ALLOWED_HEADERS") shouldBe "v"
            malformedOf(EventFrames.frame(headers + ("h0" to "v")))
        }
    }

    context("hostile streams") {
        test("fail as malformed or not at all for any bytes") {
            checkAll(garbage) { bytes ->
                isMalformedOrRead(bytes) shouldBe true
            }
        }

        test("fail as malformed when any bit of a message is flipped") {
            checkAll(genA = headerMaps, genB = payloads, genC = Arb.int(0..Int.MAX_VALUE)) { headers, payload, at ->
                val frame = EventFrames.frame(headers, payload)
                val index = at % frame.size
                val bit = at % Byte.SIZE_BITS
                frame[index] = (frame[index].toInt() xor (BIT shl bit)).toByte()

                malformedOf(frame)
            }
        }

        test("fail as malformed when headers lie about their lengths behind valid checksums") {
            checkAll(genA = garbage, genB = payloads) { headers, payload ->
                val frame = EventFrames.sealed(headers = headers, payload = payload)

                isMalformedOrRead(frame) shouldBe true
            }
        }

        test("fail as malformed when the stream ends inside a message") {
            checkAll(headerMaps, payloads, Arb.int(1..Int.MAX_VALUE)) { headers, payload, cut ->
                val frame = EventFrames.frame(headers, payload)
                val kept = frame.copyOfRange(fromIndex = 0, toIndex = frame.size - 1 - cut % (frame.size - 1))

                malformedOf(kept)
            }
        }

        test("fail as malformed when a header names more bytes than its message holds") {
            val longName = byteArrayOf(LYING_LENGTH, NAME)
            val longValue = byteArrayOf(1, NAME, STRING_TYPE, LYING_LENGTH, LYING_LENGTH)

            malformedOf(EventFrames.sealed(headers = longName, payload = ByteArray(0)))
            malformedOf(EventFrames.sealed(headers = longValue, payload = ByteArray(0)))
        }

        test("refuse a declared length below the smallest message and above the largest one") {
            val frame = EventFrames.frame(mapOf(":event-type" to "End"))

            malformedOf(lengthOf(frame, EventMessages.SMALLEST - 1))
            malformedOf(lengthOf(frame, EventMessages.LARGEST + 1))
        }
    }
})

private fun lengthOf(frame: ByteArray, length: Int): ByteArray {
    val copy = frame.copyOf()
    val buffer = ByteBuffer.wrap(copy)
    buffer.putInt(length)
    return copy
}

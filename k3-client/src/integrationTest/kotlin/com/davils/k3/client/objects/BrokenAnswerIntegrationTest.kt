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

import com.davils.k3.client.Client
import com.davils.k3.client.ClientBuilder
import com.davils.k3.client.fixture.failure
import com.davils.k3.client.fixture.value
import com.davils.k3.core.contract.select.InputSerialization
import com.davils.k3.core.contract.select.OutputSerialization
import com.davils.k3.core.contract.select.SelectRequest
import com.davils.k3.core.failure.Failure
import com.davils.k3.core.model.ObjectKey
import com.davils.k3.fixture.client.TestClients
import com.davils.k3.fixture.pki.TestPki
import com.davils.k3.fixture.server.BrokenAnswer
import com.davils.k3.fixture.server.BrokenServer
import com.davils.k3.fixture.server.Ending
import com.davils.kontinuity.core.backoff.fixed
import com.davils.kore.core.outcome.Outcome
import com.davils.krypt.tls.NamedGroup
import com.davils.krypt.tls.TlsContext
import com.davils.krypt.tls.TlsRole
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.fold
import kotlinx.coroutines.flow.toList
import kotlinx.io.bytestring.ByteString
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

private const val SIZE: Int = 100_000
private const val HALF: Int = SIZE / 2
private const val ROUNDS: Int = 15
private const val HEX: Int = 16
private const val LINE_END: String = "\r\n"

private val key: ObjectKey = ObjectKey.parse("report")
private val classical: List<NamedGroup> = listOf(NamedGroup.X25519)
private val whole: ByteArray = ByteArray(SIZE) { 1 }
private val half: ByteArray = whole.copyOf(HALF)

private val declared: String = headOf("200 OK", "Content-Length: $SIZE")
private val ranged: String =
    headOf("206 Partial Content", "Content-Length: $SIZE", "Content-Range: bytes 0-${SIZE - 1}/${SIZE * 2}")
private val chunked: String = headOf("200 OK", "Transfer-Encoding: chunked")
private val halfChunk: ByteArray = chunkOf(half)

private val selection: SelectRequest = SelectRequest(
    expression = "SELECT * FROM S3Object",
    expressionType = "SQL",
    inputSerialization = InputSerialization(),
    outputSerialization = OutputSerialization(),
)

private fun headOf(vararg lines: String): String =
    (listOf("HTTP/1.1 ${lines.first()}") + lines.drop(1)).joinToString(separator = "") { line -> line + LINE_END }

private fun chunkOf(bytes: ByteArray): ByteArray {
    val size = bytes.size.toString(HEX) + LINE_END
    return size.encodeToByteArray() + bytes + LINE_END.encodeToByteArray()
}

private suspend fun sizeOf(chunks: Flow<ByteString>, pause: Duration = Duration.ZERO): Int =
    chunks.fold(0) { size, chunk ->
        delay(pause)
        size + chunk.size
    }

private suspend fun usingServer(
    tls: TlsContext? = null,
    attempts: Int = 2,
    configure: ClientBuilder.() -> Unit = {},
    answer: (Int) -> BrokenAnswer,
    test: suspend (Client, BrokenServer) -> Unit,
) {
    val broken = BrokenServer(tls, answer)
    broken.started().use { server ->
        val connected = TestClients.broken(server) {
            resilience {
                this.attempts = attempts
                backoff = fixed(Duration.ZERO)
            }
            configure()
        }
        connected.use { client -> test(client, server) }
    }
}

private fun Client.objects(): Objects = bucket(TestClients.bucket()).objects

class BrokenAnswerIntegrationTest : FunSpec({
    context("an answer whose connection broke") {
        val answers = mapOf(
            "with a declared length" to BrokenAnswer(declared, half, Ending.Closed),
            "with a declared length and a reset" to BrokenAnswer(declared, half, Ending.Reset),
            "of a range" to BrokenAnswer(ranged, half, Ending.Closed),
            "of a range and a reset" to BrokenAnswer(ranged, half, Ending.Reset),
            "in chunks" to BrokenAnswer(chunked, halfChunk, Ending.Closed),
            "in chunks and a reset" to BrokenAnswer(chunked, halfChunk, Ending.Reset),
        )

        answers.forEach { (name, answer) ->
            test("never counts as a whole object $name") {
                usingServer(attempts = 1, answer = { answer }) { client, _ ->
                    val objects = client.objects()
                    val outcomes = List(ROUNDS) {
                        listOf(
                            objects.get(key),
                            objects.read(key) { _, chunks -> sizeOf(chunks) },
                            objects.read(key) { _, chunks -> sizeOf(chunks, 1.milliseconds) },
                        )
                    }

                    val ends = outcomes.flatten()
                    ends.filterNot { end -> (end as? Outcome.Failure)?.failure is Failure.Transport }.shouldBeEmpty()
                }
            }
        }

        test("is read again by a call that reads it whole") {
            val answer = { request: Int ->
                val cut = BrokenAnswer(declared, half, Ending.Closed)
                cut.takeIf { request == 1 } ?: BrokenAnswer(declared, whole, Ending.Silent)
            }
            usingServer(answer = answer) { client, server ->
                val found = client.objects().get(key)

                found.value().content shouldBe ByteString(whole)
                server.requests shouldBe 2
            }
        }

        test("is never read again by a call that streams it") {
            usingServer(answer = { BrokenAnswer(declared, half, Ending.Closed) }) { client, server ->
                val outcome = client.objects().read(key) { _, chunks -> sizeOf(chunks) }

                outcome.failure().shouldBeInstanceOf<Failure.Transport>().isSent shouldBe true
                server.requests shouldBe 1
            }
        }

        test("ends a selection instead of passing for all of its records") {
            usingServer(answer = { BrokenAnswer(chunked, ByteArray(0), Ending.Closed) }) { client, server ->
                val storage = client.bucket(TestClients.bucket()).storage

                storage.select(key, selection) { events -> events.toList() }.failure()
                server.requests shouldBe 1
            }
        }

        test("is a broken connection and no failure of TLS when TLS was not closed") {
            val pki = TestPki.shared()
            val server = pki.context(pki.serverIdentity(), TlsRole.Server) { namedGroups = classical }
            val trusted = pki.context { namedGroups = classical }
            val answer = BrokenAnswer(declared, half, Ending.Closed)
            usingServer(tls = server, attempts = 1, configure = { tls = trusted }, answer = { answer }) { client, _ ->
                val objects = client.objects()
                repeat(ROUNDS) {
                    val got = objects.get(key)
                    val streamed = objects.read(key) { _, chunks -> sizeOf(chunks) }

                    got.failure().shouldBeInstanceOf<Failure.Transport>()
                    streamed.failure().shouldBeInstanceOf<Failure.Transport>()
                }
            }
        }
    }

    context("a server that falls silent") {
        val patience: ClientBuilder.() -> Unit = {
            connectTimeout = 200.milliseconds
            socketTimeout = 200.milliseconds
        }

        listOf(
            "before the answer" to BrokenAnswer(head = "", body = ByteArray(0), ending = Ending.Silent),
            "inside the answer" to BrokenAnswer(declared, half, Ending.Silent),
        ).forEach { (name, answer) ->
            test("ends a call after the socket timeout $name") {
                usingServer(attempts = 1, configure = patience, answer = { answer }) { client, _ ->
                    val objects = client.objects()

                    val got = objects.get(key).failure()
                    val streamed = objects.read(key) { _, chunks -> sizeOf(chunks) }.failure()

                    got.shouldBeInstanceOf<Failure.Transport>().isTimeout shouldBe true
                    streamed.shouldBeInstanceOf<Failure.Transport>().isTimeout shouldBe true
                }
            }
        }
    }
})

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

package com.davils.k3.client.internal.execution

import com.davils.k3.core.checksum.Checksum
import com.davils.k3.core.checksum.ChecksumAlgorithm
import com.davils.k3.core.checksum.Checksummer
import com.davils.k3.core.failure.Failure
import com.davils.k3.core.failure.FailureException
import com.davils.kapi.runtime.client.ApiClient
import com.davils.kapi.runtime.client.call.Call
import com.davils.kapi.runtime.client.call.Exchange
import com.davils.kapi.runtime.client.stream.StreamEvent
import com.davils.kapi.runtime.client.stream.StreamOpening
import com.davils.kapi.runtime.client.stream.bytes
import com.davils.kore.core.outcome.Outcome
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.launch
import kotlinx.io.bytestring.ByteString

private const val FULL_RANGE: Int = 200
private const val MALFORMED: String = "the stream of the answer is malformed"

internal class StreamRead<T>(
    private val api: ApiClient,
    private val isVerified: Boolean,
    private val consume: suspend (Answer, Flow<ByteString>) -> T,
) {
    suspend fun read(call: Call): Sending<T> = coroutineScope {
        val opening = CompletableDeferred<StreamOpening?>()
        val ended = CompletableDeferred<Outcome<Exchange, Failure>>()
        val chunks = Channel<ByteString>(Channel.RENDEZVOUS)
        val pump = launch {
            api.bytes(call) { head -> opening.complete(head) }.collect { event ->
                when (event) {
                    is StreamEvent.Item -> chunks.send(event.value)
                    is StreamEvent.Ended -> ended.complete(Outcome.Success(event.exchange))
                    is StreamEvent.Malformed -> ended.complete(Outcome.Failure(Failure.Malformed(MALFORMED)))
                }
            }
            chunks.close()
            opening.complete(null)
        }
        val head = opening.await()
        val sending = head?.let { found -> consumed(found, chunks, ended) } ?: refused(ended.await())
        pump.cancel()
        sending
    }

    private suspend fun consumed(
        head: StreamOpening,
        chunks: Channel<ByteString>,
        ended: CompletableDeferred<Outcome<Exchange, Failure>>,
    ): Sending<T> {
        val answer = Answer(status = head.status, headers = head.headers, content = ByteString())
        val expected = expectedOf(answer)
        val body = flow {
            val checksummer = expected?.let { checksum -> Checksummer.of(checksum.algorithm) }
            var held: ByteString? = null
            for (chunk in chunks) {
                held?.let { previous -> emit(previous) }
                checksummer?.update(chunk)
                held = chunk
            }
            val failure = failureOf(ended.await())
            if (failure != null) throw FailureException(failure)
            verify(expected, checksummer)
            held?.let { last -> emit(last) }
        }
        val outcome = try {
            Outcome.Success(consume(answer, body))
        } catch (failed: FailureException) {
            Outcome.Failure(failed.failure)
        }
        return Sending(outcome, serverTime = Executor.serverTimeOf(answer), isFinal = true)
    }

    private fun failureOf(end: Outcome<Exchange, Failure>): Failure? = when (end) {
        is Outcome.Failure -> end.failure
        is Outcome.Success -> (end.value as? Exchange.Failed)?.let { failed -> Faults.of(failed.failure) }
    }

    private fun refused(end: Outcome<Exchange, Failure>): Sending<T> = when (end) {
        is Outcome.Failure -> Sending(end)
        is Outcome.Success -> refused(end.value)
    }

    private fun refused(exchange: Exchange): Sending<T> = when (exchange) {
        is Exchange.Failed -> {
            Sending(Outcome.Failure(Faults.of(exchange.failure)))
        }

        is Exchange.Answered -> {
            val answer = Answer(status = exchange.status, headers = exchange.headers, content = exchange.content)
            Sending(Outcome.Failure(Codec.refusalOf(answer)), serverTime = Executor.serverTimeOf(answer))
        }
    }

    private fun expectedOf(answer: Answer): Checksum? {
        if (!isVerified || answer.status != FULL_RANGE) return null
        return ChecksumAlgorithm.entries.firstNotNullOfOrNull { algorithm -> fullOf(answer, algorithm) }
    }

    private fun fullOf(answer: Answer, algorithm: ChecksumAlgorithm): Checksum? {
        val checksum = answer.header(algorithm.header)?.let { text -> Checksum.parseOrNull(algorithm, text) }
        return checksum?.takeIf(Checksum::isFullObject)
    }

    private fun verify(expected: Checksum?, checksummer: Checksummer?) {
        val actual = checksummer?.finish()
        if (expected == null || actual == null || actual.value == expected.value) return
        val mismatch = Failure.ChecksumMismatch(expected.algorithm, expected = expected.value, actual = actual.value)
        throw FailureException(mismatch)
    }
}

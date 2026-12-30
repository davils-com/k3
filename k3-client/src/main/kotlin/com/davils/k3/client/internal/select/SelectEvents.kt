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

import com.davils.k3.client.internal.execution.Codec
import com.davils.k3.client.objects.SelectEvent
import com.davils.k3.core.contract.select.SelectProgress
import com.davils.k3.core.contract.select.SelectStats
import com.davils.k3.core.failure.ErrorCode
import com.davils.k3.core.failure.Failure
import com.davils.k3.core.failure.FailureException
import com.davils.kore.core.outcome.Outcome
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.io.bytestring.ByteString
import kotlinx.serialization.DeserializationStrategy

private const val OK: Int = 200
private const val ERROR: String = "error"
private const val CUT: String = "the selection ended without its end event"

internal object SelectEvents {
    private val events: Map<String, (ByteString) -> SelectEvent> = mapOf(
        "Records" to { payload -> SelectEvent.Records(payload) },
        "Stats" to { payload -> SelectEvent.Stats(decoded(SelectStats.serializer(), payload)) },
        "Progress" to { payload -> SelectEvent.Progress(decoded(SelectProgress.serializer(), payload)) },
        "Cont" to { _ -> SelectEvent.Continuation },
        "End" to { _ -> SelectEvent.End },
    )

    fun of(chunks: Flow<ByteString>): Flow<SelectEvent> = flow {
        var isEnded = false
        EventStream.messages(chunks).collect { message ->
            val event = eventOf(message)
            isEnded = isEnded || event == SelectEvent.End
            event?.let { found -> emit(found) }
        }
        if (!isEnded) throw EventMessages.malformed(CUT)
    }

    private fun eventOf(message: EventMessage): SelectEvent? {
        if (message.header(":message-type") == ERROR) throw failureOf(message)
        val type = message.header(":event-type") ?: return null
        return events[type]?.invoke(message.payload)
    }

    private fun <T> decoded(deserializer: DeserializationStrategy<T>, payload: ByteString): T =
        when (val outcome = Codec.decode(deserializer, payload)) {
            is Outcome.Success -> outcome.value
            is Outcome.Failure -> throw FailureException(outcome.failure)
        }

    private fun failureOf(message: EventMessage): FailureException {
        val code = message.header(":error-code")?.let(ErrorCode::parseOrNull) ?: ErrorCode.InternalError
        val failure = Failure.Service(status = OK, code = code, detail = message.header(":error-message").orEmpty())
        return FailureException(failure)
    }
}

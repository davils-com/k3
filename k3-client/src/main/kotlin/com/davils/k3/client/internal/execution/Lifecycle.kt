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

@file:OptIn(ExperimentalAtomicApi::class)

package com.davils.k3.client.internal.execution

import com.davils.k3.core.failure.Failure
import com.davils.kore.core.outcome.Outcome
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.concurrent.atomics.AtomicReference
import kotlin.concurrent.atomics.ExperimentalAtomicApi
import kotlin.concurrent.atomics.update
import kotlin.time.Duration

internal class Lifecycle {
    private val state = AtomicReference(State.Open)

    private val active = MutableStateFlow(0)

    val isOpen: Boolean get() = state.load() == State.Open

    suspend fun <T> tracked(block: suspend () -> Outcome<T, Failure>): Outcome<T, Failure> {
        active.update { count -> count + 1 }
        return try {
            val refusal = refusalOf(state.load())
            refusal?.let { found -> Outcome.Failure(found) } ?: block()
        } finally {
            active.update { count -> count - 1 }
        }
    }

    suspend fun drain(timeout: Duration): Boolean {
        state.update { current -> State.Draining.takeIf { current == State.Open } ?: current }
        val drained = withTimeoutOrNull(timeout) { active.first { count -> count == 0 } }
        return drained != null
    }

    fun close(): Boolean = state.exchange(State.Closed) != State.Closed

    private fun refusalOf(current: State): Failure? = when (current) {
        State.Open -> null
        State.Draining -> Failure.Rejected(Guard.DRAINING)
        State.Closed -> Failure.Closed
    }

    private enum class State {
        Open,
        Draining,
        Closed,
    }
}

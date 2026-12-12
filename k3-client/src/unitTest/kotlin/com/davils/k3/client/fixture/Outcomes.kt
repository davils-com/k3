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

package com.davils.k3.client.fixture

import com.davils.k3.core.failure.Failure
import com.davils.kore.core.outcome.Outcome
import io.kotest.matchers.types.shouldBeInstanceOf
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.toList

internal fun <T> Outcome<T, Failure>.success(): T = shouldBeInstanceOf<Outcome.Success<T>>().value

internal fun <T> Outcome<T, Failure>.failure(): Failure = shouldBeInstanceOf<Outcome.Failure<Failure>>().failure

internal inline fun <reified F : Failure> Outcome<*, Failure>.failsWith(): F {
    val failed = shouldBeInstanceOf<Outcome.Failure<Failure>>()
    return failed.failure.shouldBeInstanceOf<F>()
}

internal suspend fun <T> soleOf(outcomes: Flow<Outcome<T, Failure>>): Outcome<T, Failure> = outcomes.toList().single()

internal suspend fun <T> successesOf(outcomes: Flow<Outcome<T, Failure>>): List<T> {
    val collected = outcomes.toList()
    return collected.map { outcome -> outcome.success() }
}

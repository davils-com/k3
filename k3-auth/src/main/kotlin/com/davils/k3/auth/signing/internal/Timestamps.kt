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

package com.davils.k3.auth.signing.internal

import kotlin.time.Instant

private const val DATE_LENGTH: Int = 8

internal object Timestamps {
    fun of(instant: Instant): String {
        val whole = Instant.fromEpochSeconds(instant.epochSeconds)
        return whole.toString().filterNot { character -> character == '-' || character == ':' }
    }

    fun dateOf(timestamp: String): String = timestamp.take(DATE_LENGTH)
}

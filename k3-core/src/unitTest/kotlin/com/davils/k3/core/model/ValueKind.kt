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

package com.davils.k3.core.model

import com.davils.k3.core.Limits
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.shouldBe
import kotlinx.serialization.KSerializer
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

internal const val VALID: String = "value"
internal const val BLANK: String = " "
internal const val QUOTED_BLANK: String = "\" \""

internal class ValueKind<T : Any>(
    val parseOrNull: (String) -> T?,
    val parse: (String) -> T,
    val serializer: KSerializer<T>,
    val constants: List<T>,
) {
    fun check() {
        val value = parse(VALID)
        value.toString() shouldBe VALID
        parseOrNull(VALID) shouldBe value
        listOf("", BLANK, "a\u0000b", "a".repeat(Limits.MAX_IDENTIFIER_LENGTH + 1)).forEach { text ->
            parseOrNull(text) shouldBe null
        }
        shouldThrow<IllegalArgumentException> { parse(BLANK) }
        Json.decodeFromString(serializer, Json.encodeToString(serializer, value)) shouldBe value
        shouldThrow<SerializationException> { Json.decodeFromString(serializer, QUOTED_BLANK) }
        constants.forEach { constant -> parseOrNull(constant.toString()) shouldBe constant }
    }
}

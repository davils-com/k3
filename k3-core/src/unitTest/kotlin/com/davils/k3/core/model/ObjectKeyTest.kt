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
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.ints.shouldBeLessThan
import io.kotest.matchers.shouldBe
import io.kotest.property.Arb
import io.kotest.property.arbitrary.string
import io.kotest.property.checkAll

private const val MAX_LENGTH: Int = 1_100

class ObjectKeyTest : FunSpec({
    context("an object key") {
        test("is any text of one to 1024 bytes in UTF-8") {
            ObjectKey.parse("photos/2026/a b+c?.jpg").value shouldBe "photos/2026/a b+c?.jpg"
            val longest = "a".repeat(Limits.MAX_OBJECT_KEY_BYTES)
            val widest = "ä".repeat(Limits.MAX_OBJECT_KEY_BYTES / 2)
            ObjectKey.parseOrNull(longest)?.value shouldBe longest
            ObjectKey.parseOrNull(widest)?.value shouldBe widest
        }

        test("is refused when empty, too long or not valid UTF-16") {
            val refused = listOf(
                "",
                "a".repeat(Limits.MAX_OBJECT_KEY_BYTES + 1),
                "ä".repeat(Limits.MAX_OBJECT_KEY_BYTES / 2 + 1),
                "a\uD800b",
            )
            refused.forEach { text -> ObjectKey.parseOrNull(text) shouldBe null }
            shouldThrow<IllegalArgumentException> { ObjectKey.parse("") }
        }

        test("sorts by its text and shows itself safely") {
            (ObjectKey.parse("a") < ObjectKey.parse("b")) shouldBe true
            ObjectKey.parse("a\u0007b").toString() shouldBe "a\\u{0007}b"
        }

        test("of any text stays within its limit") {
            checkAll(Arb.string(0..MAX_LENGTH)) { text ->
                val key = ObjectKey.parseOrNull(text)?.value.orEmpty()
                val size = key.encodeToByteArray().size
                size shouldBeLessThan Limits.MAX_OBJECT_KEY_BYTES + 1
            }
        }
    }
})

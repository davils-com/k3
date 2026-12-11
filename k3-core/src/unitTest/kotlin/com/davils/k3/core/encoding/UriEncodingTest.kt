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

@file:OptIn(DavilsInternal::class)

package com.davils.k3.core.encoding

import com.davils.kore.core.annotation.DavilsInternal
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.kotest.property.Arb
import io.kotest.property.arbitrary.string
import io.kotest.property.checkAll
import java.net.URLDecoder

private val allowed: Set<Char> = ('A'..'Z').toSet() + ('a'..'z') + ('0'..'9') + setOf('-', '.', '_', '~', '%')

private const val MAX_LENGTH: Int = 64

class UriEncodingTest : FunSpec({
    context("a component") {
        test("keeps only the unreserved characters") {
            UriEncoding.component("a b/c+d~e_f.g-h") shouldBe "a%20b%2Fc%2Bd~e_f.g-h"
            UriEncoding.component("äö€") shouldBe "%C3%A4%C3%B6%E2%82%AC"
            UriEncoding.component("*") shouldBe "%2A"
        }

        test("of any text holds only unreserved characters and escapes and decodes to the text") {
            checkAll(Arb.string(0..MAX_LENGTH)) { text ->
                val encoded = UriEncoding.component(text)
                encoded.all { character -> character in allowed } shouldBe true
                val isWellFormed = runCatching { text.encodeToByteArray(throwOnInvalidSequence = true) }.isSuccess
                if (isWellFormed) URLDecoder.decode(encoded, Charsets.UTF_8) shouldBe text
            }
        }
    }

    context("a path") {
        test("keeps every slash") {
            UriEncoding.path("photos/2026/a b.jpg") shouldBe "photos/2026/a%20b.jpg"
            UriEncoding.path("//") shouldBe "//"
        }
    }
})

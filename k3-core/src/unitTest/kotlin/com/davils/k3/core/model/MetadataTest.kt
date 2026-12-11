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
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldNotContain

private const val OWNER: String = "owner"
private const val TEAM: String = "team-a"
private const val TABBED: String = "tab\there"

class MetadataTest : FunSpec({
    test("keeps keys in lower case and finds them ignoring case") {
        val metadata = Metadata.of(mapOf("Owner" to TEAM, "x" to TABBED))
        metadata.entries.keys shouldBe setOf(OWNER, "x")
        metadata["OWNER"] shouldBe TEAM
        metadata["missing"] shouldBe null
        metadata.bytes shouldBe OWNER.length + TEAM.length + "x".length + TABBED.length
        Metadata.None.entries shouldBe emptyMap()
    }

    test("shows only its keys") {
        Metadata.of(mapOf("token" to "secret-value")).toString() shouldNotContain "secret-value"
    }

    test("accepts exactly the limit and refuses one byte more") {
        val key = "k"
        val atLimit = "v".repeat(Limits.MAX_METADATA_BYTES - key.length)
        Metadata.ofOrNull(mapOf(key to atLimit))?.bytes shouldBe Limits.MAX_METADATA_BYTES
        Metadata.ofOrNull(mapOf(key to atLimit + "v")) shouldBe null
    }

    test("refuses keys that are no tokens, clashing keys and control characters") {
        listOf(
            mapOf("" to "v"),
            mapOf("a b" to "v"),
            mapOf("a:b" to "v"),
            mapOf("Key" to "1", "key" to "2"),
            mapOf("key" to "line\nbreak"),
            mapOf("key" to "nul\u0000"),
        ).forEach { entries -> Metadata.ofOrNull(entries) shouldBe null }
        shouldThrow<IllegalArgumentException> { Metadata.of(mapOf("a b" to "v")) }
    }
})

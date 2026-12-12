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

import com.davils.k3.core.contract.common.Tag
import com.davils.k3.core.contract.tagging.Tagging
import com.davils.k3.core.failure.Failure
import com.davils.kore.core.outcome.Outcome
import com.davils.kxml.core.limit.XmlLimits
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import io.kotest.property.Arb
import io.kotest.property.arbitrary.bind
import io.kotest.property.arbitrary.byte
import io.kotest.property.arbitrary.byteArray
import io.kotest.property.arbitrary.choice
import io.kotest.property.arbitrary.element
import io.kotest.property.arbitrary.int
import io.kotest.property.arbitrary.list
import io.kotest.property.arbitrary.map
import io.kotest.property.checkAll
import kotlinx.io.bytestring.ByteString
import kotlinx.io.bytestring.encodeToByteString

private const val MAX_TEXT: Int = 48
private const val MAX_TAGS: Int = 10
private const val MAX_GARBAGE: Int = 512
private const val ASCII_END: Int = 0x7f
private const val BMP_END: Int = 0xD7FF
private const val PRIVATE_START: Int = 0xE000
private const val PRIVATE_END: Int = 0xFFFD
private const val ASTRAL_START: Int = 0x10000
private const val ASTRAL_END: Int = 0x10FFFF

private val hostileText: Arb<Int> = Arb.choice(
    Arb.element('<'.code, '>'.code, '&'.code, '"'.code, '\''.code, ' '.code, '\t'.code, '\n'.code, ']'.code),
    Arb.int(' '.code..ASCII_END),
    Arb.int(ASCII_END..BMP_END),
    Arb.int(PRIVATE_START..PRIVATE_END),
    Arb.int(ASTRAL_START..ASTRAL_END),
)

private val texts: Arb<String> = Arb.list(hostileText, 1..MAX_TEXT).map { codepoints ->
    buildString { codepoints.forEach { codepoint -> appendCodePoint(codepoint) } }
}

private val tags: Arb<Tag> = Arb.bind(texts, texts) { key, value -> Tag(key = key, value = value) }

private val taggings: Arb<Tagging> = Arb.list(tags, 0..MAX_TAGS).map { found -> Tagging(found) }

private fun Outcome<*, Failure>.isMalformedOrSuccess(): Boolean =
    this is Outcome.Success || (this as Outcome.Failure).failure is Failure.Malformed

private fun decodedTagging(bytes: ByteString): Outcome<Tagging, Failure> = Codec.decode(Tagging.serializer(), bytes)

private fun document(body: String): ByteString =
    "<Tagging xmlns=\"http://s3.amazonaws.com/doc/2006-03-01/\">$body</Tagging>".encodeToByteString()

class CodecTest : FunSpec({
    context("documents K3 writes") {
        test("read every text back as it was written, whatever markup it holds") {
            checkAll(taggings) { tagging ->
                val encoded = Codec.encode(Tagging.serializer(), tagging)

                decodedTagging(encoded) shouldBe Outcome.Success(tagging)
            }
        }
    }

    context("hostile answers") {
        test("never throw and fail as malformed for any bytes") {
            checkAll(Arb.byteArray(Arb.int(0..MAX_GARBAGE), Arb.byte())) { bytes ->
                decodedTagging(ByteString(bytes)).isMalformedOrSuccess() shouldBe true
            }
        }

        test("never throw for a document of K3 with any byte changed or cut off") {
            checkAll(taggings, Arb.int(0..Int.MAX_VALUE), Arb.byte()) { tagging, at, replacement ->
                val bytes = Codec.encode(Tagging.serializer(), tagging).toByteArray()
                val index = at % bytes.size
                val changed = bytes.copyOf()
                changed[index] = replacement

                decodedTagging(ByteString(changed)).isMalformedOrSuccess() shouldBe true
                decodedTagging(ByteString(bytes.copyOf(index))).isMalformedOrSuccess() shouldBe true
            }
        }

        test("refuse a document type, an internal entity and an external entity") {
            val laughs = """<?xml version="1.0"?><!DOCTYPE Tagging [<!ENTITY a "aaaaaaaaaa">""" +
                """<!ENTITY b "&a;&a;&a;&a;&a;&a;&a;&a;&a;&a;">]><Tagging><TagSet><Tag><Key>&b;</Key>""" +
                "<Value>v</Value></Tag></TagSet></Tagging>"
            val external = """<?xml version="1.0"?><!DOCTYPE Tagging [<!ENTITY x SYSTEM "file:///etc/passwd">]>""" +
                "<Tagging><TagSet><Tag><Key>&x;</Key><Value>v</Value></Tag></TagSet></Tagging>"

            decodedTagging(laughs.encodeToByteString()).shouldBeMalformed()
            decodedTagging(external.encodeToByteString()).shouldBeMalformed()
            decodedTagging(document("<TagSet><Tag><Key>&undefined;</Key></Tag></TagSet>")).shouldBeMalformed()
        }

        test("read a document nested as deep as untrusted XML allows and refuse one level more") {
            val inside = XmlLimits.Untrusted.maximumDepth - 1

            decodedTagging(document(nested(inside))) shouldBe Outcome.Success(Tagging())
            decodedTagging(document(nested(inside + 1))).shouldBeMalformed()
        }
    }
})

private fun nested(depth: Int): String = "<a>".repeat(depth) + "</a>".repeat(depth)

private fun Outcome<*, Failure>.shouldBeMalformed() {
    shouldBeInstanceOf<Outcome.Failure<Failure>>().failure.shouldBeInstanceOf<Failure.Malformed>()
}

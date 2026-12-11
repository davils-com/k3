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

private const val UPLOAD: String = "VXBsb2FkIElE"
private const val PARTS: Int = 3
private const val REGION_TOO_LONG: Int = 65

class IdentifierTest : FunSpec({
    val refused = listOf("", " ", "a\nb", "a".repeat(Limits.MAX_IDENTIFIER_LENGTH + 1))

    context("an entity tag") {
        test("is read with or without quotes") {
            val tag = ETag.parse("\"abc-3\"")
            tag.unquoted shouldBe "abc-3"
            tag.quoted shouldBe "\"abc-3\""
            tag.parts shouldBe PARTS
            ETag.parse("W/\"abc\"").unquoted shouldBe "abc"
            ETag.parse("abc").parts shouldBe null
            ETag.parse("abc").toString() shouldBe "abc"
        }

        test("is refused when blank or not visible") {
            refused.forEach { text -> ETag.parseOrNull(text) shouldBe null }
            shouldThrow<IllegalArgumentException> { ETag.parse("") }
        }
    }

    context("a version") {
        test("knows the null version") {
            VersionId.Null.isNull shouldBe true
            VersionId.parse("3sL4kqtJlcpXroDTDmJ").isNull shouldBe false
            VersionId.parse("null") shouldBe VersionId.Null
            VersionId.Null.toString() shouldBe "null"
        }

        test("is refused when blank or not visible") {
            refused.forEach { text -> VersionId.parseOrNull(text) shouldBe null }
            shouldThrow<IllegalArgumentException> { VersionId.parse("") }
        }
    }

    context("an upload id") {
        test("is read as visible text") {
            UploadId.parse(UPLOAD).value shouldBe UPLOAD
            UploadId.parse(UPLOAD).toString() shouldBe UPLOAD
            refused.forEach { text -> UploadId.parseOrNull(text) shouldBe null }
            shouldThrow<IllegalArgumentException> { UploadId.parse("") }
        }
    }

    context("a storage class") {
        test("names those of AWS and keeps others") {
            StorageClass.parseOrNull("STANDARD") shouldBe StorageClass.Standard
            StorageClass.parseOrNull("COLD")?.value shouldBe "COLD"
            refused.forEach { text -> StorageClass.parseOrNull(text) shouldBe null }
            val named = listOf(
                StorageClass.Standard,
                StorageClass.ReducedRedundancy,
                StorageClass.StandardInfrequentAccess,
                StorageClass.OneZoneInfrequentAccess,
                StorageClass.IntelligentTiering,
                StorageClass.Glacier,
                StorageClass.GlacierInstantRetrieval,
                StorageClass.DeepArchive,
                StorageClass.Outposts,
                StorageClass.ExpressOneZone,
            )
            named.map(StorageClass::toString).toSet().size shouldBe named.size
        }
    }

    context("a region") {
        test("is lower case letters and digits joined by hyphens") {
            Region.parse("eu-central-1") shouldBe Region.EuCentral1
            Region.UsEast1.toString() shouldBe "us-east-1"
            Region.EuWest1.value shouldBe "eu-west-1"
            listOf("", "EU", "eu--1", "-eu", "eu-", "a".repeat(REGION_TOO_LONG)).forEach { text ->
                Region.parseOrNull(text) shouldBe null
            }
            shouldThrow<IllegalArgumentException> { Region.parse("EU") }
        }
    }

    context("a part number") {
        test("lies between the first and the last part") {
            PartNumber.of(1) shouldBe PartNumber.First
            PartNumber.of(Limits.LAST_PART_NUMBER) shouldBe PartNumber.Last
            PartNumber.ofOrNull(0) shouldBe null
            PartNumber.ofOrNull(Limits.LAST_PART_NUMBER + 1) shouldBe null
            (PartNumber.First < PartNumber.Last) shouldBe true
            PartNumber.of(PARTS).toString() shouldBe "$PARTS"
            shouldThrow<IllegalArgumentException> { PartNumber.of(0) }
        }
    }
})

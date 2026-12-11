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
import io.kotest.property.Arb
import io.kotest.property.arbitrary.string
import io.kotest.property.checkAll

private const val MAX_LENGTH: Int = 300
private const val DNS_TOO_LONG: Int = 64

class BucketNameTest : FunSpec({
    context("a bucket name") {
        test("is read when it has no slash, whitespace or control character") {
            BucketName.parse("photos").value shouldBe "photos"
            BucketName.parse("My_Bucket").toString() shouldBe "My_Bucket"
            val longest = "a".repeat(Limits.MAX_BUCKET_NAME_LENGTH)
            BucketName.parseOrNull(longest)?.value shouldBe longest
        }

        test("is refused when empty, too long or holding a separator") {
            val refused = listOf("", "a".repeat(Limits.MAX_BUCKET_NAME_LENGTH + 1), "a/b", "a b", "a\nb", "a\u0000b")
            refused.forEach { text -> BucketName.parseOrNull(text) shouldBe null }
            shouldThrow<IllegalArgumentException> { BucketName.parse("a/b") }
        }

        test("of any text never holds a slash or whitespace") {
            checkAll(Arb.string(0..MAX_LENGTH)) { text ->
                val name = BucketName.parseOrNull(text)?.value.orEmpty()
                name.none { character -> character == '/' || character.isWhitespace() } shouldBe true
            }
        }
    }

    context("the addressing of a bucket name") {
        test("is DNS compatible only within the rules of AWS") {
            BucketName.parse("my-bucket.logs").isDnsCompatible shouldBe true
            BucketName.parse("my-bucket.logs").isVirtualHostable shouldBe false
            BucketName.parse("my-bucket").isVirtualHostable shouldBe true
            BucketName.parse("ab").isVirtualHostable shouldBe false
            listOf(
                "ab",
                "a".repeat(DNS_TOO_LONG),
                "My-Bucket",
                "-bucket",
                "bucket-",
                "a..b",
                "192.168.1.1",
                "a_b",
            ).forEach { text ->
                BucketName.parse(text).isDnsCompatible shouldBe false
            }
        }

        test("names the zone of a directory bucket") {
            val directory = BucketName.parse("logs--usw2-az1--x-s3")
            directory.isDirectory shouldBe true
            directory.zone shouldBe "usw2-az1"
            BucketName.parse("logs").zone shouldBe null
            BucketName.parse("--x-s3").zone shouldBe null
        }
    }
})

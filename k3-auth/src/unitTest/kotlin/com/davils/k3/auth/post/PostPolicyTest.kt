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

package com.davils.k3.auth.post

import com.davils.k3.auth.fixture.AwsExamples
import com.davils.k3.auth.signing.SigV4
import com.davils.k3.auth.signing.internal.SigningKeys
import com.davils.k3.core.model.BucketName
import com.davils.k3.core.model.ObjectKey
import com.davils.k3.core.model.Region
import com.davils.kore.core.outcome.getOrNull
import com.davils.krypt.core.encoding.Base64
import com.davils.krypt.core.encoding.Hex
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import io.kotest.matchers.string.shouldContain
import io.kotest.matchers.string.shouldNotContain
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant

private const val ACL: String = "acl"
private const val PRIVATE: String = "private"
private const val USER_PREFIX: String = "user/"
private const val LONGER: Long = 3
private const val PUBLIC_READ: String = "public-read"
private const val LIMIT: Long = 10_485_760
private const val BUCKET: String = "sigv4examplebucket"
private const val SESSION: String = "token"
private val photo: ObjectKey = ObjectKey.parse("photo.jpg")
private val expiration: Instant = AwsExamples.moment + 1.hours
private val signer = SigV4(Region.UsEast1)

class PostPolicyTest : FunSpec({
    context("a policy") {
        test("is written as the JSON S3 checks and signed with the key of the day") {
            val policy = postPolicy(expiration) {
                bucket(BucketName.parse(BUCKET))
                keyStartsWith("user/user1/")
                exactly(field = ACL, value = PUBLIC_READ)
                startsWith(field = "Content-Type", prefix = "image/")
                contentLength(0..LIMIT)
            }
            val credentials = AwsExamples.credentialsOf(session = SESSION)
            val form = signer.signPost(
                policy = policy,
                credentials = credentials,
                at = AwsExamples.moment,
                target = AwsExamples.virtual(bucket = BUCKET),
            )
            val encoded = form.fields["policy"].shouldNotBeNull()
            val outcome = Base64.decode(encoded)
            val decoded = outcome.getOrNull().shouldNotBeNull()
            val document = decoded.toByteArray().decodeToString()
            val key = SigningKeys.of(
                secret = credentials.secretAccessKey,
                date = "20130524",
                region = "us-east-1",
                service = "s3",
            )

            document shouldBe
                """{"expiration":"2013-05-24T01:00:00Z","conditions":[{"bucket":"sigv4examplebucket"},""" +
                """["starts-with","${'$'}key","user/user1/"],{"acl":"public-read"},""" +
                """["starts-with","${'$'}Content-Type","image/"],["content-length-range",0,$LIMIT],""" +
                """{"x-amz-algorithm":"AWS4-HMAC-SHA256"},""" +
                """{"x-amz-credential":"AKIAIOSFODNN7EXAMPLE/20130524/us-east-1/s3/aws4_request"},""" +
                """{"x-amz-date":"20130524T000000Z"},{"x-amz-security-token":"token"}]}"""
            form.fields["x-amz-signature"] shouldBe Hex.encode(SigningKeys.sign(key, encoded))
            form.fields[ACL] shouldBe PUBLIC_READ
            form.fields.containsKey("bucket") shouldBe false
            form.url shouldBe "https://sigv4examplebucket.s3.amazonaws.com/"
            form.toString() shouldNotContain encoded
            policy.toString() shouldContain "conditions=5"
            policy.expiration shouldBe expiration
        }

        test("leaves out the security token without a session") {
            val policy = postPolicy(expiration) { key(photo) }
            val form = signer.signPost(
                policy = policy,
                credentials = AwsExamples.credentials,
                at = AwsExamples.moment,
                target = AwsExamples.virtual(),
            )

            form.fields.containsKey("x-amz-security-token") shouldBe false
        }

        test("may name the exact key and needs a sensible length range") {
            val policy = postPolicy(expiration) { key(photo) }

            policy.fields shouldBe mapOf("key" to photo.value)
            shouldThrow<IllegalArgumentException> { PostCondition.ContentLength(minimum = 2, maximum = 1) }
            shouldThrow<IllegalArgumentException> { PostCondition.ContentLength(minimum = -1, maximum = 1) }
        }
    }

    context("conditions") {
        test("compare by their parts and show no values") {
            val exactly = PostCondition.Exactly(field = ACL, value = PRIVATE)
            val starts = PostCondition.StartsWith(field = "key", prefix = USER_PREFIX)
            val length = PostCondition.ContentLength(minimum = 1, maximum = 2)

            exactly shouldBe PostCondition.Exactly(field = ACL, value = PRIVATE)
            exactly.hashCode() shouldBe PostCondition.Exactly(field = ACL, value = PRIVATE).hashCode()
            exactly shouldNotBe PostCondition.Exactly(field = ACL, value = PUBLIC_READ)
            exactly shouldNotBe starts
            exactly.toString() shouldNotContain PRIVATE
            starts shouldBe PostCondition.StartsWith(field = "key", prefix = USER_PREFIX)
            starts.hashCode() shouldBe PostCondition.StartsWith(field = "key", prefix = USER_PREFIX).hashCode()
            starts shouldNotBe PostCondition.StartsWith(field = "key", prefix = "team/")
            starts shouldNotBe length
            starts.toString() shouldNotContain USER_PREFIX
            length shouldBe PostCondition.ContentLength(minimum = 1, maximum = 2)
            length.hashCode() shouldBe PostCondition.ContentLength(minimum = 1, maximum = 2).hashCode()
            length shouldNotBe PostCondition.ContentLength(minimum = 1, maximum = LONGER)
            length shouldNotBe exactly
            length.toString() shouldContain "1..2"
        }
    }
})

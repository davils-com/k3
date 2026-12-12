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

import com.davils.k3.auth.credentials.CredentialsProvider
import com.davils.k3.client.fixture.Reply
import com.davils.k3.client.fixture.S3Mock
import com.davils.k3.client.fixture.bucketName
import com.davils.k3.client.fixture.failsWith
import com.davils.k3.client.fixture.mockClient
import com.davils.k3.client.fixture.tlsContext
import com.davils.k3.client.objects.Body
import com.davils.k3.client.objects.CopySource
import com.davils.k3.client.objects.PutOptions
import com.davils.k3.core.endpoint.Endpoint
import com.davils.k3.core.failure.ErrorCode
import com.davils.k3.core.failure.Failure
import com.davils.k3.core.model.ObjectKey
import com.davils.k3.core.model.Region
import com.davils.kapi.runtime.core.conditional.HttpDate
import com.davils.kore.core.outcome.Outcome
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import io.kotest.matchers.string.shouldStartWith
import io.kotest.matchers.types.shouldBeInstanceOf
import kotlinx.io.bytestring.encodeToByteString
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

private const val AMZ_DATE: String = "x-amz-date"
private const val INTERNAL_ERROR: String = "InternalError"

private const val THREE_ATTEMPTS: Int = 3
private const val CONFLICT: Int = 409
private const val OVERSIZED: Int = 2_000
private const val RESPONSE_LIMIT: Long = 1_024

private val key = ObjectKey.parse("report.csv")
private val body = Body.Bytes("hello".encodeToByteString())
private val moment = Instant.parse("2026-11-14T10:00:00Z")

private fun errorXml(code: String, region: String? = null): String =
    "<Error><Code>$code</Code><Message>m</Message><RequestId>r1</RequestId>" +
        region?.let { found -> "<Region>$found</Region>" }.orEmpty() +
        "</Error>"

class ExecutorTest : FunSpec({
    context("retries") {
        test("retry an idempotent call after a server error and succeed") {
            val mock = S3Mock()
            mock.reply(status = 500, body = errorXml(INTERNAL_ERROR))
            mock.reply(headers = mapOf("etag" to "\"e\""))
            mockClient(mock).use { client ->
                val objects = client.bucket(bucketName).objects
                val outcome = objects.put(key, body)

                outcome.shouldBeInstanceOf<Outcome.Success<*>>()
                mock.requests.size shouldBe 2
                mock.requests.map { seen -> seen.header("x-amz-checksum-crc32c") }.toSet() shouldBe setOf("mnG7TA==")
            }
        }

        test("stop after the configured attempts") {
            val mock = S3Mock()
            mockClient(mock, attempts = 3).use { client ->
                val objects = client.bucket(bucketName).objects
                val outcome = objects.put(key, body)

                outcome.failsWith<Failure.Service>()
                mock.requests.size shouldBe THREE_ATTEMPTS
            }
        }

        test("never retry an unsafe call that reached the server") {
            val mock = S3Mock()
            mock.reply(status = 500, body = errorXml(INTERNAL_ERROR))
            mockClient(mock).use { client ->
                val objects = client.bucket(bucketName).objects
                val outcome = objects.put(key, body, PutOptions(isCreateOnly = true))

                outcome.shouldBeInstanceOf<Outcome.Failure<Failure>>()
                mock.requests.size shouldBe 1
            }
        }

        test("retry an unsafe call that S3 throttled") {
            val mock = S3Mock()
            mock.reply(status = 503, body = errorXml("SlowDown"))
            mock.reply()
            mockClient(mock).use { client ->
                val objects = client.bucket(bucketName).objects
                val outcome = objects.put(key, body, PutOptions(isCreateOnly = true))

                outcome.shouldBeInstanceOf<Outcome.Success<*>>()
                mock.requests.size shouldBe 2
            }
        }

        test("never retry a permanent refusal") {
            val mock = S3Mock()
            mock.reply(status = 403, body = errorXml("AccessDenied"))
            mockClient(mock).use { client ->
                val objects = client.bucket(bucketName).objects
                val failure = objects.head(key).shouldBeInstanceOf<Outcome.Failure<Failure>>().failure

                failure.shouldBeInstanceOf<Failure.Service>().code shouldBe ErrorCode.AccessDenied
                mock.requests.size shouldBe 1
            }
        }
    }

    context("errors") {
        test("read the error document S3 sends") {
            val mock = S3Mock()
            mock.reply(status = 409, body = errorXml("BucketNotEmpty"), headers = mapOf("x-amz-id-2" to "h"))
            mockClient(mock).use { client ->
                val buckets = client.buckets
                val failure = buckets.delete(bucketName).shouldBeInstanceOf<Outcome.Failure<Failure>>().failure
                val service = failure.shouldBeInstanceOf<Failure.Service>()

                service.code shouldBe ErrorCode.parseOrNull("BucketNotEmpty")
                service.status shouldBe CONFLICT
                service.requestId shouldBe "r1"
                service.extendedRequestId shouldBe "h"
            }
        }

        test("name an error by its status when the body says nothing") {
            val mock = S3Mock()
            mock.reply(status = 404, headers = mapOf("x-amz-request-id" to "r2"))
            mock.reply(status = 418)
            mockClient(mock).use { client ->
                val objects = client.bucket(bucketName).objects
                val missing = objects.head(key).failsWith<Failure.Service>()
                val odd = objects.head(key).failsWith<Failure.Service>()

                missing.isNotFound shouldBe true
                missing.requestId shouldBe "r2"
                odd.code shouldBe ErrorCode.Unknown
            }
        }

        test("treat an error inside an answer with status 200 as a failure") {
            val mock = S3Mock()
            mock.reply(status = 200, body = errorXml(INTERNAL_ERROR))
            mock.reply(status = 200, body = "<CopyObjectResult><ETag>\"c\"</ETag></CopyObjectResult>")
            mockClient(mock).use { client ->
                val objects = client.bucket(bucketName).objects
                val source = CopySource(bucketName, key)
                val outcome = objects.copy(ObjectKey.parse("copy.csv"), source)

                outcome.shouldBeInstanceOf<Outcome.Success<*>>()
                mock.requests.size shouldBe 2
            }
        }

        test("report a document that cannot be read") {
            val mock = S3Mock()
            mock.reply(body = "not xml")
            mock.reply(body = "<Other/>")
            mockClient(mock).use { client ->
                val buckets = client.buckets
                buckets.region(bucketName).failsWith<Failure.Malformed>()
                buckets.region(bucketName).failsWith<Failure.Malformed>()
            }
        }

        test("report credentials that cannot be resolved") {
            val mock = S3Mock()
            val failing = CredentialsProvider { Outcome.Failure(Failure.Credentials("none")) }
            val throwing = CredentialsProvider { error("broken") }
            mockClient(mock) { credentials = failing }.use { client ->
                val buckets = client.buckets
                val exists = buckets.exists(bucketName)
                exists
                    .shouldBeInstanceOf<Outcome.Failure<Failure>>()
                    .failure shouldBe Failure.Credentials("none")
            }
            mockClient(mock) { credentials = throwing }.use { client ->
                val buckets = client.buckets
                buckets.exists(bucketName).failsWith<Failure.Credentials>()
            }
            mock.requests.size shouldBe 0
        }

        test("refuse an answer larger than the limit") {
            val mock = S3Mock()
            mock.reply(body = "<LocationConstraint>" + "x".repeat(OVERSIZED) + "</LocationConstraint>")
            mockClient(mock) { maxResponseBytes = RESPONSE_LIMIT }.use { client ->
                val buckets = client.buckets
                buckets.region(bucketName).failsWith<Failure.TooLarge>()
            }
        }
    }

    context("corrections") {
        test("follow a region redirect of AWS once and remember it") {
            val mock = S3Mock()
            mock.reply(status = 301, body = errorXml(code = "PermanentRedirect", region = "eu-west-1"))
            mock.reply()
            mock.reply()
            val context = tlsContext()
            mockClient(mock) {
                endpoint = Endpoint.aws(Region.EuCentral1)
                region = Region.EuCentral1
                isPlainHttpAllowed = false
                tls = context
            }.use { client ->
                val buckets = client.buckets
                buckets.exists(bucketName).shouldBeInstanceOf<Outcome.Success<Boolean>>().value shouldBe true
                buckets.exists(bucketName).shouldBeInstanceOf<Outcome.Success<Boolean>>()

                mock.requests.map { seen -> seen.host } shouldBe listOf(
                    "photos.s3.eu-central-1.amazonaws.com",
                    "photos.s3.eu-west-1.amazonaws.com",
                    "photos.s3.eu-west-1.amazonaws.com",
                )
                mock.requests[1].header("authorization").orEmpty() shouldContain "/eu-west-1/s3/"
            }
        }

        test("not redirect away from an endpoint that is not AWS") {
            val mock = S3Mock()
            mock.reply(status = 301, body = errorXml(code = "PermanentRedirect", region = "eu-west-1"))
            mockClient(mock).use { client ->
                val buckets = client.buckets
                buckets.exists(bucketName).shouldBeInstanceOf<Outcome.Failure<Failure>>()
                mock.requests.size shouldBe 1
            }
        }

        test("correct the clock by the time S3 reports") {
            val mock = S3Mock()
            val server = moment + 30.minutes
            val date = HttpDate(server.epochSeconds).toString()
            mock.reply(status = 403, body = errorXml("RequestTimeTooSkewed"), headers = mapOf("date" to date))
            mock.reply()
            mockClient(mock) { clock = FixedClock(moment) }.use { client ->
                val buckets = client.buckets
                buckets.exists(bucketName).shouldBeInstanceOf<Outcome.Success<Boolean>>()

                mock.requests[0].header(AMZ_DATE) shouldBe "20261114T100000Z"
                mock.requests[1].header(AMZ_DATE) shouldBe "20261114T103000Z"
            }
        }

        test("not correct the clock without the time of the server") {
            val mock = S3Mock()
            mock.fallback = { Reply(status = 403, body = errorXml("RequestTimeTooSkewed")) }
            mockClient(mock, attempts = 2) { clock = FixedClock(moment) }.use { client ->
                val buckets = client.buckets
                buckets.exists(bucketName).shouldBeInstanceOf<Outcome.Failure<Failure>>()
                mock.requests.map { seen -> seen.header(AMZ_DATE) }.toSet() shouldBe setOf("20261114T100000Z")
            }
        }
    }

    context("requests") {
        test("are signed with the credentials and address the bucket by path") {
            val mock = S3Mock()
            mock.reply()
            mockClient(mock).use { client ->
                val objects = client.bucket(bucketName).objects
                objects.put(ObjectKey.parse("a b/ü.txt"), body)

                mock.last.path shouldBe "/photos/a%20b/%C3%BC.txt"
                mock.last.header("authorization").orEmpty() shouldStartWith "AWS4-HMAC-SHA256 Credential=AKIA"
                mock.last.header("x-amz-checksum-crc32c") shouldBe "mnG7TA=="
            }
        }
    }
})

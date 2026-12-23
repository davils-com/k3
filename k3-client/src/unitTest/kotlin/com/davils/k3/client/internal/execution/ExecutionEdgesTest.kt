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

import com.davils.k3.client.client
import com.davils.k3.client.fixture.FailingLogger
import com.davils.k3.client.fixture.RecordingLogger
import com.davils.k3.client.fixture.Reply
import com.davils.k3.client.fixture.S3Mock
import com.davils.k3.client.fixture.SECRET_KEY
import com.davils.k3.client.fixture.bucketName
import com.davils.k3.client.fixture.failsWith
import com.davils.k3.client.fixture.mockClient
import com.davils.k3.client.fixture.soleOf
import com.davils.k3.client.fixture.success
import com.davils.k3.client.fixture.tlsContext
import com.davils.k3.client.objects.Body
import com.davils.k3.client.objects.GetOptions
import com.davils.k3.core.endpoint.Endpoint
import com.davils.k3.core.failure.ErrorCode
import com.davils.k3.core.failure.Failure
import com.davils.k3.core.model.ObjectKey
import com.davils.k3.core.model.Region
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldContain
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.ints.shouldBeGreaterThanOrEqual
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldNotContain
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.toList
import kotlinx.io.bytestring.ByteString
import java.io.IOException
import kotlin.time.Duration.Companion.seconds
import java.net.http.HttpClient as JdkHttpClient

private const val CRC32C: String = "x-amz-checksum-crc32c"
private const val WEST: String = "eu-west-1"

private const val REDIRECTS: Int = 4
private const val LOGGED_CALLS: Int = 3
private const val RESET: String = "reset"

private val key = ObjectKey.parse("k")

private fun redirect(region: String?): String =
    "<Error><Code>PermanentRedirect</Code>" + region?.let { found -> "<Region>$found</Region>" }.orEmpty() + "</Error>"

class ExecutionEdgesTest : FunSpec({
    context("the transport") {
        test("retries a read after the connection broke and logs every failed attempt without secrets") {
            val mock = S3Mock()
            val logger = RecordingLogger()
            mock.replyWith { throw IOException(RESET) }
            mock.reply()
            mockClient(mock) { this.logger = logger }.use { client ->
                val buckets = client.buckets
                buckets.exists(bucketName).success() shouldBe true
                mock.requests shouldHaveSize 2
                logger.messages shouldContain "an S3 call failed"
                logger.events.joinToString().shouldNotContain(SECRET_KEY)
            }
        }

        test("ends a streamed read whose connection broke before the answer") {
            val mock = S3Mock()
            mock.fallback = { throw IOException(RESET) }
            mockClient(mock, attempts = 1).use { client ->
                val objects = client.bucket(bucketName).objects
                val outcome = objects.read(key) { _, chunks -> chunks.toList() }
                outcome.failsWith<Failure.Transport>()
            }
        }

        test("names a server error without a readable body by its status") {
            val mock = S3Mock()
            mock.reply(status = 500, body = "oops")
            mockClient(mock, attempts = 1).use { client ->
                val buckets = client.buckets
                buckets.exists(bucketName).failsWith<Failure.Service>().code shouldBe
                    ErrorCode.InternalError
            }
        }

        test("configures the client of the JDK never to follow redirects and to speak TLS through krypt") {
            val context = tlsContext()
            val plain = mockClient(S3Mock())
            val secure = client {
                credentials = plain.configuration.credentials
                tls = context
            }
            val withoutTls = JdkHttpClient.newBuilder()
            Transports.secured(withoutTls, plain.configuration)
            withoutTls.build().followRedirects() shouldBe JdkHttpClient.Redirect.NEVER
            val withTls = JdkHttpClient.newBuilder()
            Transports.secured(withTls, secure.configuration)
            val connected = withTls.build().sslContext()
            connected.clientSessionContext shouldBe context.sslContext.clientSessionContext
            plain.close()
            secure.close()
        }
    }

    context("streamed bodies") {
        test("send a body whose length is a multiple of the chunk size") {
            val mock = S3Mock()
            mock.reply()
            val exact = ByteString(ByteArray(ChunkedBody.CHUNK_SIZE) { 1 })
            mockClient(mock).use { client ->
                val objects = client.bucket(bucketName).objects
                val body = Body.Stream(length = exact.size.toLong()) { flowOf(exact) }
                objects.put(key, body).success()
                mock.last.header("x-amz-decoded-content-length") shouldBe ChunkedBody.CHUNK_SIZE.toString()
            }
        }

        test("read an empty object and one whose checksum covers parts only") {
            val mock = S3Mock()
            mock.reply(headers = mapOf(CRC32C to "AAAAAA=="))
            mock.reply(body = "data", headers = mapOf(CRC32C to "AAAAAA==-2"))
            mock.reply(status = 206, body = "data", headers = mapOf(CRC32C to "AAAAAA=="))
            mockClient(mock).use { client ->
                val objects = client.bucket(bucketName).objects
                objects.read(key) { _, chunks -> chunks.toList().size }.success() shouldBe 0
                objects.read(key) { _, chunks -> chunks.toList().size }.success() shouldBe 1
                objects.read(key, GetOptions(range = 0L..3L)) { _, chunks -> chunks.toList().size }.success() shouldBe 1
            }
        }
    }

    context("corrections") {
        test("ignore a redirect without a region, without a bucket or to a region already known") {
            val mock = S3Mock()
            val logger = RecordingLogger()
            mock.reply(status = 301, body = redirect(null))
            mock.reply(status = 301, body = redirect(WEST))
            mock.reply(status = 301, body = redirect(WEST))
            mock.reply(status = 301, body = redirect(WEST))
            val context = tlsContext()
            mockClient(mock, attempts = 1) {
                endpoint = Endpoint.aws(Region.EuCentral1)
                region = Region.EuCentral1
                isPlainHttpAllowed = false
                tls = context
                this.logger = logger
            }.use { client ->
                val buckets = client.buckets
                buckets.exists(bucketName).failsWith<Failure.Service>()
                soleOf(buckets.list()).failsWith<Failure.Service>()
                buckets.exists(bucketName).failsWith<Failure.Service>()
                mock.requests shouldHaveSize REDIRECTS
                logger.messages shouldContain "S3 answered that a bucket lives in another region"
            }
        }

        test("log a clock correction and ignore a date that cannot be read") {
            val mock = S3Mock()
            val logger = RecordingLogger()
            val skewed = "<Error><Code>RequestTimeTooSkewed</Code></Error>"
            mock.reply(status = 403, body = skewed, headers = mapOf("date" to "Fri, 13 Nov 2026 10:00:00 GMT"))
            mock.reply(status = 403, body = skewed, headers = mapOf("date" to "Fri, 13 Nov 2026 10:00:00 GMT"))
            mock.fallback = { Reply(status = 403, body = skewed, headers = mapOf("date" to "not a date")) }
            mockClient(mock, attempts = 1) { this.logger = logger }.use { client ->
                val buckets = client.buckets
                buckets.exists(bucketName).failsWith<Failure.Service>()
                logger.messages shouldContain "corrected the clock by the offset S3 reported"
                buckets.exists(bucketName).failsWith<Failure.Service>()
            }
        }
    }

    context("the lifecycle") {
        test("drains twice and after closing without harm and logs both") {
            val mock = S3Mock()
            val logger = RecordingLogger()
            val client = mockClient(mock) { this.logger = logger }
            client.drain(1.seconds) shouldBe true
            client.drain(1.seconds) shouldBe true
            client.close()
            client.drain(1.seconds) shouldBe true
            logger.messages shouldContain "drained the S3 client"
            logger.messages shouldContain "closed the S3 client"
        }

        test("never fails a call, the drain or the close when the logger throws") {
            val mock = S3Mock()
            val logger = FailingLogger()
            mock.replyWith { throw IOException(RESET) }
            mock.reply()
            val client = mockClient(mock) { this.logger = logger }

            client.buckets.exists(bucketName).success() shouldBe true
            client.drain(1.seconds) shouldBe true
            client.close()

            logger.calls shouldBeGreaterThanOrEqual LOGGED_CALLS
        }
    }
})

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

package com.davils.k3.client

import com.davils.k3.auth.credentials.staticCredentials
import com.davils.k3.client.bucket.BucketCreation
import com.davils.k3.client.fixture.RecordingLogger
import com.davils.k3.client.fixture.S3Mock
import com.davils.k3.client.fixture.bucketName
import com.davils.k3.client.fixture.credentials
import com.davils.k3.client.fixture.mockClient
import com.davils.k3.client.fixture.shouldBeValue
import com.davils.k3.client.fixture.success
import com.davils.k3.client.uploads.UploadOptions
import com.davils.k3.client.uploads.UploadedPart
import com.davils.k3.core.checksum.Checksum
import com.davils.k3.core.checksum.ChecksumAlgorithm
import com.davils.k3.core.endpoint.Addressing
import com.davils.k3.core.endpoint.Endpoint
import com.davils.k3.core.model.ETag
import com.davils.k3.core.model.ObjectKey
import com.davils.k3.core.model.ObjectOwnership
import com.davils.k3.core.model.PartNumber
import com.davils.k3.core.model.Region
import com.davils.k3.core.model.StorageClass
import com.davils.knot.shutdown.shutdown
import com.davils.kollect.core.meterRegistry
import com.davils.kollect.core.trace.Tracer
import com.davils.konfetti.core.eventBus
import com.davils.kontinuity.bulkhead.bulkheadConfig
import com.davils.kontinuity.circuitbreaker.circuitBreakerConfig
import com.davils.kontinuity.ratelimiter.rateLimiterConfig
import com.davils.kore.core.validation.report.ValidationException
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.coroutineScope
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

class ClientEdgesTest : FunSpec({
    context("the builder") {
        test("takes every setting and reports them through the configuration") {
            coroutineScope {
                val owner = CoroutineScope(coroutineContext + Job())
                val registry = meterRegistry()
                val bus = eventBus(owner)
                val logger = RecordingLogger()
                val mock = S3Mock()
                mock.reply()
                mockClient(
                    mock,
                    protections = {
                        isUncertainRetried = false
                        circuitBreaker = circuitBreakerConfig { }
                        bulkhead = bulkheadConfig { }
                        rateLimiter = rateLimiterConfig { }
                    },
                ) {
                    name = "archive"
                    addressing = Addressing.PathStyle
                    this.logger = logger
                    meters = registry
                    tracer = Tracer.None
                    events = bus
                }.use { client ->
                    val buckets = client.buckets
                    val configuration = client.configuration
                    configuration.name shouldBe "archive"
                    configuration.addressing shouldBe Addressing.PathStyle
                    configuration.logger shouldBe logger
                    configuration.meters shouldBe registry
                    configuration.events shouldBe bus
                    configuration.tracer shouldBe Tracer.None
                    configuration.resilience.isUncertainRetried shouldBe false
                    configuration.resilience.toString() shouldContain "circuitBreaker=true"
                    buckets.exists(bucketName).success() shouldBe true
                }
                owner.cancel()
            }
        }

        test("describes a resilience without protections") {
            mockClient(S3Mock()).use { client ->
                client.configuration.resilience.toString() shouldContain "rateLimiter=false"
            }
        }
    }

    context("validation") {
        test("refuses a name that is too long, a timeout that never ends and a private address over plain http") {
            val failure = shouldThrow<ValidationException> {
                client {
                    credentials = staticCredentials(credentials())
                    name = "n".repeat(65)
                    requestTimeout = Duration.INFINITE
                    endpoint = Endpoint.parse("http://10.0.0.1:9000")
                    isPlainHttpAllowed = true
                }
            }
            failure.report.errors.map { violation -> violation.code } shouldBe listOf(
                ViolationCodes.INVALID_NAME,
                ViolationCodes.INVALID_DURATION,
                ViolationCodes.PLAIN_HTTP,
            )
        }
    }

    context("the environment") {
        test("keeps the builder when no variable is set and reads the process by default") {
            client {
                environment(com.davils.knot.environment.Environment.EMPTY)
                credentials = staticCredentials(credentials())
                endpoint = Endpoint.parse("http://localhost:9000")
                isPlainHttpAllowed = true
            }.use { client -> client.configuration.region shouldBe Region.UsEast1 }
            val builder = ClientBuilder()
            builder.environment()
            builder.credentials.shouldNotBeNull()
        }
    }

    context("the shutdown") {
        test("drains for five seconds unless told otherwise") {
            val client = mockClient(S3Mock())
            coroutineScope {
                shutdown(this) { s3(client) }.initiate().isClean shouldBe true
            }
        }
    }

    context("values") {
        test("of buckets and uploads compare by value") {
            shouldBeValue(
                {
                    BucketCreation(
                        region = Region.EuWest1,
                        isObjectLockEnabled = true,
                        ownership = ObjectOwnership.ObjectWriter,
                    )
                },
                BucketCreation(),
            )
            shouldBeValue({ BucketCreation() }, BucketCreation(region = Region.EuWest1))
            shouldBeValue({ UploadOptions(storageClass = StorageClass.Glacier) }, UploadOptions())
            shouldBeValue({ UploadOptions() }, UploadOptions(storageClass = StorageClass.Glacier))
            val checksum = Checksum.parseOrNull(ChecksumAlgorithm.Crc32c, "AAAAAA==")
            shouldBeValue(
                { UploadedPart(PartNumber.First, ETag.parse("\"a\""), checksum) },
                UploadedPart(PartNumber.First, ETag.parse("\"a\"")),
            )
        }

        test("of the client describe it") {
            mockClient(S3Mock()).use { client ->
                val objects = client.bucket(bucketName).objects
                objects.toString() shouldBe "Objects(photos)"
                objects.delete(ObjectKey.parse("k")).toString() shouldContain "Failure"
                client.drain(1.seconds) shouldBe true
            }
        }
    }
})

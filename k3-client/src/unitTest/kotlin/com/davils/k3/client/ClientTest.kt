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

import com.davils.k3.client.fixture.Reply
import com.davils.k3.client.fixture.S3Mock
import com.davils.k3.client.fixture.bucketName
import com.davils.k3.client.fixture.failure
import com.davils.k3.client.fixture.mockClient
import com.davils.k3.client.fixture.success
import com.davils.k3.core.failure.Failure
import com.davils.k3.core.model.ObjectKey
import com.davils.knot.shutdown.shutdown
import com.davils.kollect.core.health.Health
import com.davils.kollect.core.health.HealthStatus
import com.davils.kontinuity.bulkhead.bulkheadConfig
import com.davils.kontinuity.circuitbreaker.circuitBreakerConfig
import com.davils.kontinuity.circuitbreaker.countBased
import com.davils.kontinuity.ratelimiter.rateLimiterConfig
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

private const val CALLS: Int = 3

private val key = ObjectKey.parse("k")

class ClientTest : FunSpec({
    context("health") {
        test("is up while open, degraded while the breaker refuses and down once drained") {
            val mock = S3Mock()
            val breaker = circuitBreakerConfig {
                slidingWindow = countBased(2)
                minimumNumberOfCalls = 2
            }
            mockClient(mock, attempts = 1, protections = { circuitBreaker = breaker }).use { client ->
                val buckets = client.buckets
                client.check() shouldBe Health.Up
                repeat(CALLS) { buckets.exists(bucketName) }
                buckets.exists(bucketName).failure() shouldBe Failure.Rejected("circuit-open")
                client.check().status shouldBe HealthStatus.Degraded
                client.drain(1.seconds) shouldBe true
                client.check().status shouldBe HealthStatus.Down
            }
        }
    }

    context("drain and close") {
        test("refuse new calls while draining and wait for running ones") {
            val mock = S3Mock()
            mock.reply()
            val gate = CompletableDeferred<Unit>()
            mockClient(mock).use { client ->
                val objects = client.bucket(bucketName).objects
                val buckets = client.buckets
                coroutineScope {
                    val running = async {
                        objects.read(key) { _, _ -> gate.await() }
                    }
                    delay(50.milliseconds)
                    val draining = async { client.drain(5.seconds) }
                    delay(50.milliseconds)
                    buckets.exists(bucketName).failure() shouldBe Failure.Rejected("draining")
                    gate.complete(Unit)
                    draining.await() shouldBe true
                    running.await().success()
                }
            }
        }

        test("report a drain that did not end in time") {
            val mock = S3Mock()
            mock.reply()
            val gate = CompletableDeferred<Unit>()
            mockClient(mock).use { client ->
                val objects = client.bucket(bucketName).objects
                coroutineScope {
                    val running = async {
                        objects.read(key) { _, _ -> gate.await() }
                    }
                    delay(50.milliseconds)
                    client.drain(10.milliseconds) shouldBe false
                    gate.complete(Unit)
                    running.await()
                }
            }
        }

        test("fail every call once closed and close only once") {
            val mock = S3Mock()
            val client = mockClient(mock)
            client.close()
            client.close()
            client.buckets.exists(bucketName).failure() shouldBe Failure.Closed
            client.check().status shouldBe HealthStatus.Down
            client.toString() shouldContain "localhost:9000"
        }
    }

    context("protections") {
        test("refuse calls a bulkhead or a rate limiter does not admit") {
            val mock = S3Mock()
            mock.fallback = { Reply(status = 200, body = "") }
            val limiter = rateLimiterConfig {
                limitForPeriod = 1
                limitRefreshPeriod = 1.minutes
                timeout = Duration.ZERO
            }
            mockClient(mock, protections = { rateLimiter = limiter }).use { client ->
                val buckets = client.buckets
                buckets.exists(bucketName).success() shouldBe true
                buckets.exists(bucketName).failure() shouldBe Failure.Rejected("rate-limited")
            }
            val gate = CompletableDeferred<Unit>()
            val single = bulkheadConfig {
                maxConcurrentCalls = 1
                maxWaitingCalls = 0
            }
            mockClient(mock, protections = { bulkhead = single }).use { client ->
                val objects = client.bucket(bucketName).objects
                val buckets = client.buckets
                coroutineScope {
                    val running = async {
                        objects.read(key) { _, _ -> gate.await() }
                    }
                    delay(50.milliseconds)
                    buckets.exists(bucketName).failure() shouldBe Failure.Rejected("saturated")
                    gate.complete(Unit)
                    running.await()
                }
            }
        }
    }

    context("shutdown") {
        test("drain and close the client in a coordinated shutdown") {
            val mock = S3Mock()
            val client = mockClient(mock)
            coroutineScope {
                val report = shutdown(this) { s3(client, drainTimeout = 1.seconds) }.initiate()

                report.isClean shouldBe true
                report.tasks.map { task -> task.name.value } shouldBe listOf("s3-drain", "s3-close")
            }
            client.buckets.exists(bucketName).failure() shouldBe Failure.Closed
        }

        test("refuse a drain timeout that is negative or not finite") {
            val mock = S3Mock()
            mockClient(mock).use { client ->
                coroutineScope {
                    shouldThrow<IllegalArgumentException> { shutdown(this) { s3(client, drainTimeout = (-1).seconds) } }
                    shouldThrow<IllegalArgumentException> {
                        shutdown(
                            this,
                        ) { s3(client, drainTimeout = Duration.INFINITE) }
                    }
                }
            }
        }
    }
})

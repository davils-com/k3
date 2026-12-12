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

import com.davils.k3.client.ResilienceBuilder
import com.davils.k3.client.fixture.S3Mock
import com.davils.k3.client.fixture.bucketName
import com.davils.k3.client.fixture.mockClient
import com.davils.k3.core.failure.Failure
import com.davils.k3.core.model.ObjectKey
import com.davils.kapi.runtime.core.conditional.HttpDate
import com.davils.kore.core.outcome.Outcome
import com.davils.kore.core.validation.report.ValidationException
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.comparables.shouldBeGreaterThanOrEqualTo
import io.kotest.matchers.comparables.shouldBeLessThan
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import io.kotest.matchers.types.shouldBeInstanceOf
import kotlin.time.Duration
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant
import kotlin.time.TimeSource

private const val THROTTLED: Int = 503
private const val RETRY_AFTER: String = "Retry-After"
private const val LONG_WAIT: String = "120"
private const val INVALID_VALUES: Int = 2

private val key = ObjectKey.parse("report.csv")
private val moment = Instant.parse("2026-11-14T10:00:00Z")
private const val SLOW_DOWN: String = "<Error><Code>SlowDown</Code><Message>slow</Message></Error>"

private suspend fun waitedFor(
    mock: S3Mock,
    resilience: ResilienceBuilder.() -> Unit = {},
): Pair<Outcome<*, Failure>, Duration> = mockClient(mock, protections = resilience).use { client ->
    val started = TimeSource.Monotonic.markNow()
    val outcome = client.bucket(bucketName).objects.head(key)
    outcome to started.elapsedNow()
}

class RetryAfterTest : FunSpec({
    context("Retry-After") {
        test("wait as long as S3 asks in seconds before the next attempt") {
            val mock = S3Mock()
            mock.reply(status = THROTTLED, body = SLOW_DOWN, headers = mapOf(RETRY_AFTER to "1"))
            mock.reply()

            val (outcome, waited) = waitedFor(mock)

            outcome.shouldBeInstanceOf<Outcome.Success<*>>()
            waited shouldBeGreaterThanOrEqualTo 1.seconds
        }

        test("wait until the date S3 names, counted from the date of its answer") {
            val mock = S3Mock()
            val headers = mapOf(
                "Date" to HttpDate(moment.epochSeconds).toString(),
                RETRY_AFTER to HttpDate(moment.epochSeconds + 1).toString(),
            )
            mock.reply(status = THROTTLED, body = SLOW_DOWN, headers = headers)
            mock.reply()

            val (outcome, waited) = waitedFor(mock)

            outcome.shouldBeInstanceOf<Outcome.Success<*>>()
            waited shouldBeGreaterThanOrEqualTo 1.seconds
        }

        test("cut a longer wait to the most allowed and ignore it when no wait is allowed") {
            val capped = S3Mock()
            capped.reply(status = THROTTLED, body = SLOW_DOWN, headers = mapOf(RETRY_AFTER to LONG_WAIT))
            capped.reply()
            val ignored = S3Mock()
            ignored.reply(status = THROTTLED, body = SLOW_DOWN, headers = mapOf(RETRY_AFTER to LONG_WAIT))
            ignored.reply()

            val (_, cut) = waitedFor(capped) { maxRetryAfter = 1.seconds }
            val (_, skipped) = waitedFor(ignored) { maxRetryAfter = Duration.ZERO }

            cut shouldBeGreaterThanOrEqualTo 1.seconds
            cut shouldBeLessThan LONG_WAIT.toInt().seconds
            skipped shouldBeLessThan 1.seconds
        }

        test("wait the backoff for a date without the date of the answer and for a value that is no wait") {
            val mock = S3Mock()
            val undated = mapOf(RETRY_AFTER to HttpDate(moment.epochSeconds).toString())
            mock.reply(status = THROTTLED, body = SLOW_DOWN, headers = undated)
            mock.reply(status = THROTTLED, body = SLOW_DOWN, headers = mapOf(RETRY_AFTER to "soon"))
            mock.reply()

            val (outcome, waited) = waitedFor(mock)

            outcome.shouldBeInstanceOf<Outcome.Success<*>>()
            waited shouldBeLessThan 1.seconds
        }
    }

    context("deadline") {
        test("fail a call that runs out of its time while it waits for a retry") {
            val mock = S3Mock()
            mock.reply(status = THROTTLED, body = SLOW_DOWN, headers = mapOf(RETRY_AFTER to LONG_WAIT))
            mock.reply()

            val (outcome, waited) = waitedFor(mock) {
                maxRetryAfter = ResilienceBuilder.MAXIMUM_RETRY_AFTER
                callTimeout = 200.milliseconds
            }

            val failure = outcome.shouldBeInstanceOf<Outcome.Failure<Failure>>().failure
            failure.shouldBeInstanceOf<Failure.Transport>().isTimeout shouldBe true
            failure.isSent shouldBe true
            waited shouldBeLessThan LONG_WAIT.toInt().seconds
            mock.requests.size shouldBe 1
        }
    }

    context("configuration") {
        test("report a wait or a deadline outside its limits and describe both") {
            val failure = shouldThrow<ValidationException> {
                mockClient(S3Mock(), protections = {
                    maxRetryAfter = ResilienceBuilder.MAXIMUM_RETRY_AFTER + 1.seconds
                    callTimeout = Duration.ZERO
                })
            }

            failure.report.violations.size shouldBe INVALID_VALUES
            shouldThrow<ValidationException> { mockClient(S3Mock(), protections = { maxRetryAfter = (-1).seconds }) }
            shouldThrow<ValidationException> { mockClient(S3Mock(), protections = { callTimeout = 2.days }) }
            mockClient(S3Mock(), protections = { callTimeout = 1.minutes }).use { client ->
                val resilience = client.configuration.resilience
                resilience.callTimeout shouldBe 1.minutes
                resilience.maxRetryAfter shouldBe ResilienceBuilder.DEFAULT_MAX_RETRY_AFTER
                resilience.toString() shouldContain "callTimeout=1m"
            }
        }
    }
})

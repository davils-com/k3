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

package com.davils.k3.auth.credentials

import com.davils.k3.auth.credentials.fixture.CountingProvider
import com.davils.k3.auth.credentials.fixture.FailingLogger
import com.davils.k3.auth.credentials.fixture.MovingClock
import com.davils.k3.auth.credentials.fixture.RecordingLogger
import com.davils.k3.auth.fixture.AwsExamples
import com.davils.k3.core.failure.Failure
import com.davils.knot.environment.environment
import com.davils.kore.core.outcome.Outcome
import com.davils.kore.core.outcome.getOrNull
import com.davils.krypt.core.SecretText
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import io.kotest.matchers.string.shouldNotContain
import io.kotest.matchers.types.shouldBeInstanceOf
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.runTest
import java.util.concurrent.atomic.AtomicInteger
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

private const val HIDDEN_VALUE: String = "wJalrXUtnFEMI"
private const val ACCESS: String = "AWS_ACCESS_KEY_ID"
private const val KEY_VARIABLE: String = "AWS_SECRET_ACCESS_KEY"
private const val SESSION_VARIABLE: String = "AWS_SESSION_TOKEN"
private const val SESSION: String = "session"
private const val KEY_ID: String = "AKIA"
private const val OFFLINE: String = "offline"
private const val FRESH: String = "resolved fresh S3 credentials"
private const val TOO_LONG: Int = 129
private val start: Instant = Instant.parse("2026-11-14T10:00:00Z")
private val static = AwsExamples.credentialsOf(accessKeyId = KEY_ID, secret = HIDDEN_VALUE)

private fun unavailable(reason: String): Outcome<Credentials, Failure.Credentials> =
    Outcome.Failure(Failure.Credentials(reason))

private suspend fun resolvedFrom(variables: Map<String, String>): Outcome<Credentials, Failure.Credentials> =
    environmentCredentials(environment { layer(variables) }).resolve()

private suspend fun resolvedOf(variables: Map<String, String>): Credentials {
    val outcome = resolvedFrom(variables)
    return outcome.getOrNull().shouldNotBeNull()
}

private suspend fun isUnavailable(variables: Map<String, String>): Boolean = resolvedFrom(variables) is Outcome.Failure

private fun Credentials.session(): String? = sessionToken?.reveal { characters -> String(characters) }

class CredentialsTest : FunSpec({
    context("credentials") {
        test("expire at their time, early by a margin, and never without one") {
            val expiring = AwsExamples.credentialsOf(expiration = start + 10.minutes)

            expiring.isExpiredAt(start) shouldBe false
            expiring.isExpiredAt(start, margin = 10.minutes) shouldBe true
            static.isExpiredAt(start) shouldBe false
        }

        test("keep their secrets out of their description") {
            val described = AwsExamples.credentialsOf(session = SESSION, expiration = start).toString()

            described shouldNotContain AwsExamples.EXAMPLE_KEY
            described shouldNotContain SESSION
            described shouldContain AwsExamples.ACCESS_KEY
            static.toString() shouldContain "never"
        }

        test("copy their secrets, so the caller may destroy its own") {
            val secret = SecretText.of(HIDDEN_VALUE)
            val credentials = Credentials.ofOrNull(KEY_ID, secret).shouldNotBeNull()
            secret.destroy()

            credentials.secretAccessKey.isDestroyed shouldBe false
        }

        test("need a sensible key id and usable secrets") {
            val destroyed = SecretText.of(HIDDEN_VALUE).also(SecretText::destroy)

            Credentials.ofOrNull(" ", SecretText.of(HIDDEN_VALUE)) shouldBe null
            Credentials.ofOrNull("A".repeat(TOO_LONG), SecretText.of(HIDDEN_VALUE)) shouldBe null
            Credentials.ofOrNull("AK\nIA", SecretText.of(HIDDEN_VALUE)) shouldBe null
            Credentials.ofOrNull(KEY_ID, SecretText.of("")) shouldBe null
            Credentials.ofOrNull(KEY_ID, destroyed) shouldBe null
            Credentials.ofOrNull(KEY_ID, SecretText.of(HIDDEN_VALUE), sessionToken = destroyed) shouldBe null
        }
    }

    context("providers") {
        test("hand out static credentials") {
            staticCredentials(static).resolve() shouldBe Outcome.Success(static)
        }

        test("read the variables of the environment") {
            val variables = mapOf(ACCESS to KEY_ID, KEY_VARIABLE to HIDDEN_VALUE, SESSION_VARIABLE to SESSION)

            val system = environmentCredentials()

            resolvedOf(variables).session() shouldBe SESSION
            resolvedOf(variables - SESSION_VARIABLE).sessionToken shouldBe null
            resolvedOf(variables + (SESSION_VARIABLE to " ")).sessionToken shouldBe null
            isUnavailable(emptyMap()) shouldBe true
            isUnavailable(mapOf(ACCESS to KEY_ID)) shouldBe true
            isUnavailable(mapOf(ACCESS to KEY_ID, KEY_VARIABLE to " ")) shouldBe true
            isUnavailable(mapOf(KEY_VARIABLE to HIDDEN_VALUE)) shouldBe true
            system.resolve().shouldBeInstanceOf<Outcome<Credentials, Failure.Credentials>>()
        }

        test("chain to the first that resolves and name why none did") {
            val none = CredentialsProvider { unavailable("none") }
            val also = CredentialsProvider { unavailable("also none") }

            credentialsChain(none, staticCredentials(static)).resolve() shouldBe Outcome.Success(static)
            credentialsChain(none, also).resolve() shouldBe unavailable("none; also none")
            shouldThrow<IllegalArgumentException> { credentialsChain() }
        }
    }

    context("cached credentials") {
        test("are resolved once when several callers ask at the same time") {
            runTest {
                val calls = AtomicInteger(0)
                val slow = CredentialsProvider {
                    calls.incrementAndGet()
                    delay(1.minutes)
                    Outcome.Success(static)
                }
                val cached = cachedCredentials(slow)
                val callers = List(2) { async { cached.resolve() } }

                callers.awaitAll() shouldBe List(2) { Outcome.Success(static) }
                calls.get() shouldBe 1
            }
        }

        test("are kept until shortly before they expire, then refreshed") {
            val clock = MovingClock(start)
            val first = AwsExamples.credentialsOf(expiration = start + 20.minutes)
            val second = AwsExamples.credentialsOf(accessKeyId = "AKIB", expiration = start + 60.minutes)
            val source = CountingProvider(listOf(Outcome.Success(first), Outcome.Success(second)))
            val logger = RecordingLogger()
            val cached = cachedCredentials(
                provider = source,
                clock = clock,
                refreshBefore = 5.minutes,
                logger = logger,
            )

            cached.resolve() shouldBe Outcome.Success(first)
            cached.resolve() shouldBe Outcome.Success(first)
            clock.now = start + 16.minutes
            cached.resolve() shouldBe Outcome.Success(second)
            source.calls shouldBe 2
            logger.messages shouldBe List(2) { FRESH }
            logger.events.joinToString().shouldNotContain(AwsExamples.EXAMPLE_KEY)
        }

        test("resolve even when the logger throws") {
            val logger = FailingLogger()
            val source = CountingProvider(listOf(unavailable(OFFLINE), Outcome.Success(static)))
            val cached = cachedCredentials(source, logger = logger)

            cached.resolve() shouldBe unavailable(OFFLINE)
            cached.resolve() shouldBe Outcome.Success(static)
            logger.calls shouldBe 2
        }

        test("report when nothing resolves and do not keep the failure") {
            val logger = RecordingLogger()
            val source = CountingProvider(listOf(unavailable(OFFLINE), Outcome.Success(static)))
            val cached = cachedCredentials(source, logger = logger)

            cached.resolve() shouldBe unavailable(OFFLINE)
            cached.resolve() shouldBe Outcome.Success(static)
            logger.messages shouldBe listOf("no S3 credentials could be resolved", FRESH)
            cachedCredentials(CredentialsProvider { unavailable("quiet") }).resolve() shouldBe unavailable("quiet")
        }
    }
})

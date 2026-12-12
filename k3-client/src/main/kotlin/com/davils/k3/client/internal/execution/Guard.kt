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

import com.davils.k3.client.ResilienceConfiguration
import com.davils.k3.core.failure.Failure
import com.davils.kontinuity.bulkhead.BulkheadFullException
import com.davils.kontinuity.bulkhead.bulkhead
import com.davils.kontinuity.circuitbreaker.CallNotPermittedException
import com.davils.kontinuity.circuitbreaker.CircuitBreaker
import com.davils.kontinuity.circuitbreaker.circuitBreaker
import com.davils.kontinuity.circuitbreaker.circuitBreakerConfig
import com.davils.kontinuity.core.CallTimeoutException
import com.davils.kontinuity.core.Environment
import com.davils.kontinuity.core.Stage
import com.davils.kontinuity.ratelimiter.RequestNotPermittedException
import com.davils.kontinuity.ratelimiter.rateLimiter
import com.davils.kontinuity.retry.Retry
import com.davils.kontinuity.retry.retry
import com.davils.kontinuity.retry.retryConfig
import com.davils.kontinuity.timelimiter.TimeLimiter
import com.davils.kontinuity.timelimiter.timeLimiter
import com.davils.kontinuity.timelimiter.timeLimiterConfig
import com.davils.kore.core.outcome.Outcome
import kotlin.time.Duration

internal class Guard(name: String, resilience: ResilienceConfiguration, environment: Environment) {
    val policy: RetryPolicy = RetryPolicy(resilience.isUncertainRetried)

    val breaker: CircuitBreaker? = resilience.circuitBreaker?.let { base ->
        circuitBreaker(
            name = name + SERVER,
            config = circuitBreakerConfig(base) {
                failures { ignoreIf { true } }
                results { failIf<Attempt.Failed> { attempt -> attempt.isServerFault } }
            },
            environment = environment,
        )
    }

    private val retrying: Retry = retry(
        name = name + CALLS,
        config = retryConfig {
            maxAttempts = resilience.attempts
            backoff = resilience.backoff
            interval { _, _, result -> waitOf(result, resilience.maxRetryAfter) }
            failures { ignoreIf { true } }
            results { failIf<Attempt.Failed> { attempt -> attempt.isRetryable } }
        },
        environment = environment,
    )

    private val deadline: TimeLimiter? = resilience.callTimeout?.let { timeout ->
        timeLimiter(
            name = name + CALLS,
            config = timeLimiterConfig { this.timeout = timeout },
            environment = environment,
        )
    }

    private val protections: List<Stage> = listOfNotNull(
        resilience.rateLimiter?.let { config ->
            rateLimiter(
                name = name + CALLS,
                config = config,
                environment = environment,
            )
        },
        resilience.bulkhead?.let { config ->
            bulkhead(
                name = name + CALLS,
                config = config,
                environment = environment,
            )
        },
        breaker,
    )

    suspend fun <T> run(block: suspend () -> Attempt<T>): Outcome<T, Failure> {
        val attempt = try {
            guarded(block)
        } catch (_: CallNotPermittedException) {
            rejected(CIRCUIT_OPEN)
        } catch (_: BulkheadFullException) {
            rejected(SATURATED)
        } catch (_: RequestNotPermittedException) {
            rejected(RATE_LIMITED)
        } catch (_: CallTimeoutException) {
            Attempt.Failed(Failure.Transport(DEADLINE_PASSED, isSent = true, isTimeout = true), isRetryable = false)
        }
        return when (attempt) {
            is Attempt.Succeeded -> Outcome.Success(attempt.value)
            is Attempt.Failed -> Outcome.Failure(attempt.failure)
        }
    }

    private suspend fun <T> guarded(block: suspend () -> Attempt<T>): Attempt<T> {
        val protected = protections.foldRight(block) { stage, inner -> { stage.execute(inner) } }
        val limited = deadline ?: return retrying.execute(protected)
        return limited.execute { retrying.execute(protected) }
    }

    private fun waitOf(result: Any?, longest: Duration): Duration? {
        val asked = (result as? Attempt.Failed)?.retryAfter
        return asked?.takeIf { longest.isPositive() }?.coerceAtMost(longest)
    }

    private fun rejected(kind: String): Attempt.Failed = Attempt.Failed(Failure.Rejected(kind), isRetryable = false)

    companion object {
        const val CIRCUIT_OPEN: String = "circuit-open"
        const val SATURATED: String = "saturated"
        const val RATE_LIMITED: String = "rate-limited"
        const val DRAINING: String = "draining"
        private const val CALLS: String = ".calls"
        private const val DEADLINE_PASSED: String = "the call ran out of its time"
        private const val SERVER: String = ".server"
    }
}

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

import com.davils.k3.client.internal.validation.within
import com.davils.kontinuity.bulkhead.BulkheadConfig
import com.davils.kontinuity.circuitbreaker.CircuitBreakerConfig
import com.davils.kontinuity.core.backoff.Backoff
import com.davils.kontinuity.ratelimiter.RateLimiterConfig
import com.davils.kontinuity.timelimiter.TimeLimiterConfig
import com.davils.kore.core.validation.Validatable
import com.davils.kore.core.validation.ValidationScope
import kotlin.time.Duration

/**
 * How the calls of a client are tried and protected, built with [ResilienceBuilder].
 *
 * @since 1.0.0
 */
public class ResilienceConfiguration internal constructor(builder: ResilienceBuilder) : Validatable {
    /**
     * How often a call is tried at most, the first attempt included.
     *
     * @since 1.0.0
     */
    public val attempts: Int = builder.attempts

    /**
     * The wait before each further attempt.
     *
     * @since 1.0.0
     */
    public val backoff: Backoff = builder.backoff

    /**
     * Whether an idempotent operation is retried after a failure of unknown effect.
     *
     * @since 1.0.0
     */
    public val isUncertainRetried: Boolean = builder.isUncertainRetried

    /**
     * The longest wait a `Retry-After` may ask for.
     *
     * @since 1.0.0
     */
    public val maxRetryAfter: Duration = builder.maxRetryAfter

    /**
     * The deadline of one call over all its attempts, or `null`.
     *
     * @since 1.0.0
     */
    public val callTimeout: Duration? = builder.callTimeout

    /**
     * The circuit breaker, or `null`.
     *
     * @since 1.0.0
     */
    public val circuitBreaker: CircuitBreakerConfig? = builder.circuitBreaker

    /**
     * The bulkhead, or `null`.
     *
     * @since 1.0.0
     */
    public val bulkhead: BulkheadConfig? = builder.bulkhead

    /**
     * The rate limiter, or `null`.
     *
     * @since 1.0.0
     */
    public val rateLimiter: RateLimiterConfig? = builder.rateLimiter

    override fun ValidationScope.validate() {
        within(::attempts, attempts.toLong(), 1L..MAX_ATTEMPTS)
        if (maxRetryAfter !in Duration.ZERO..ResilienceBuilder.MAXIMUM_RETRY_AFTER) {
            fail(::maxRetryAfter, "must be from zero to five minutes", ViolationCodes.INVALID_DURATION)
        }
        callTimeout?.let { timeout ->
            if (!timeout.isPositive() || timeout > TimeLimiterConfig.HARD_TIMEOUT) {
                fail(::callTimeout, "must be positive and at most one day", ViolationCodes.INVALID_DURATION)
            }
        }
    }

    override fun toString(): String = "ResilienceConfiguration(attempts=$attempts, " +
        "isUncertainRetried=$isUncertainRetried, maxRetryAfter=$maxRetryAfter, callTimeout=${callTimeout ?: "none"}, " +
        "circuitBreaker=${circuitBreaker != null}, " +
        "bulkhead=${bulkhead != null}, rateLimiter=${rateLimiter != null})"

    private companion object {
        private const val MAX_ATTEMPTS: Long = 10
    }
}

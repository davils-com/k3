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
import com.davils.kore.core.validation.Validatable
import com.davils.kore.core.validation.ValidationScope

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
    }

    override fun toString(): String = "ResilienceConfiguration(attempts=$attempts, " +
        "isUncertainRetried=$isUncertainRetried, circuitBreaker=${circuitBreaker != null}, " +
        "bulkhead=${bulkhead != null}, rateLimiter=${rateLimiter != null})"

    private companion object {
        private const val MAX_ATTEMPTS: Long = 10
    }
}

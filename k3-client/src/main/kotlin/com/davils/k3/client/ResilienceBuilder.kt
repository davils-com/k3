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

import com.davils.kontinuity.bulkhead.BulkheadConfig
import com.davils.kontinuity.circuitbreaker.CircuitBreakerConfig
import com.davils.kontinuity.core.backoff.Backoff
import com.davils.kontinuity.core.backoff.Jitter
import com.davils.kontinuity.core.backoff.exponential
import com.davils.kontinuity.core.backoff.jittered
import com.davils.kontinuity.ratelimiter.RateLimiterConfig
import com.davils.kore.core.annotation.DavilsDsl
import com.davils.kore.core.dsl.ValidatingBuilder
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

/**
 * Builds the [ResilienceConfiguration] of a client: how often a call is tried and which protections of kontinuity
 * guard it.
 *
 * A builder is not thread safe and is used once.
 *
 * @since 1.0.0
 */
@DavilsDsl
public class ResilienceBuilder internal constructor() : ValidatingBuilder<ResilienceConfiguration>() {
    override val subject: String get() = "resilience"

    /**
     * How often a call is tried at most, the first attempt included; 1 to 10.
     *
     * @since 1.0.0
     */
    public var attempts: Int = DEFAULT_ATTEMPTS
        set(value) {
            checkOpen()
            field = value
        }

    /**
     * The wait before each further attempt. A throttling answer of S3 that names a `Retry-After` waits at least that
     * long.
     *
     * @since 1.0.0
     */
    public var backoff: Backoff = DEFAULT_BACKOFF
        set(value) {
            checkOpen()
            field = value
        }

    /**
     * Whether an idempotent operation is retried after a failure whose effect on the server is unknown, such as a
     * connection that broke after the request was sent. A read-only operation is always retried then, an unsafe one
     * never.
     *
     * @since 1.0.0
     */
    public var isUncertainRetried: Boolean = true
        set(value) {
            checkOpen()
            field = value
        }

    /**
     * The longest wait a `Retry-After` of S3 may ask for before a retry, from zero to [MAXIMUM_RETRY_AFTER]; a longer
     * wait is cut to it, and zero ignores `Retry-After` and waits the [backoff]. The header comes from the network, so
     * it is bounded here and never trusted as it is. An answer without one waits the [backoff].
     *
     * @since 1.0.0
     */
    public var maxRetryAfter: Duration = DEFAULT_MAX_RETRY_AFTER
        set(value) {
            checkOpen()
            field = value
        }

    /**
     * The deadline of one call through a time limiter of kontinuity, over every attempt, every wait between them and
     * the time a consumer of a streamed answer takes, positive and at most one day; `null` for none, so that only the
     * timeouts of each request apply. A call that runs out of time fails as a [com.davils.k3.core.failure.Failure.Transport]
     * that timed out and may have reached S3, and is not retried.
     *
     * @since 1.0.0
     */
    public var callTimeout: Duration? = null
        set(value) {
            checkOpen()
            field = value
        }

    /**
     * The circuit breaker every call passes, opened by failures of the server and of the connection; `null` for none.
     *
     * @since 1.0.0
     */
    public var circuitBreaker: CircuitBreakerConfig? = null
        set(value) {
            checkOpen()
            field = value
        }

    /**
     * The bulkhead that bounds the calls running at the same time; `null` for none.
     *
     * @since 1.0.0
     */
    public var bulkhead: BulkheadConfig? = null
        set(value) {
            checkOpen()
            field = value
        }

    /**
     * The rate limiter every attempt passes; `null` for none.
     *
     * @since 1.0.0
     */
    public var rateLimiter: RateLimiterConfig? = null
        set(value) {
            checkOpen()
            field = value
        }

    override fun assemble(): ResilienceConfiguration = ResilienceConfiguration(this)

    /**
     * The defaults of a resilience configuration.
     *
     * @since 1.0.0
     */
    public companion object {
        /**
         * Four attempts.
         *
         * @since 1.0.0
         */
        public const val DEFAULT_ATTEMPTS: Int = 4

        /**
         * An exponential wait from 100 milliseconds to 10 seconds with equal jitter.
         *
         * @since 1.0.0
         */
        public val DEFAULT_BACKOFF: Backoff = exponential(initial = 100.milliseconds, maximum = 10.seconds)
            .jittered(Jitter.Equal)

        /**
         * The default of [maxRetryAfter], 20 seconds.
         *
         * @since 1.0.0
         */
        public val DEFAULT_MAX_RETRY_AFTER: Duration = 20.seconds

        /**
         * The longest [maxRetryAfter], five minutes.
         *
         * @since 1.0.0
         */
        public val MAXIMUM_RETRY_AFTER: Duration = 5.minutes
    }
}

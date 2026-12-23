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

import com.davils.k3.client.bucket.Bucket
import com.davils.k3.client.bucket.Buckets
import com.davils.k3.client.bucket.DirectoryBuckets
import com.davils.k3.client.internal.execution.Executor
import com.davils.k3.client.internal.execution.Guard
import com.davils.k3.client.internal.execution.Lifecycle
import com.davils.k3.client.internal.execution.Transports
import com.davils.k3.client.lambda.ObjectLambda
import com.davils.k3.core.model.BucketName
import com.davils.kapi.runtime.client.ApiClient
import com.davils.kapi.runtime.client.apiClient
import com.davils.kapi.runtime.client.call.Timeout
import com.davils.kapi.runtime.core.destination.destinationPolicy
import com.davils.kollect.core.health.Health
import com.davils.kollect.core.health.HealthIndicator
import com.davils.kollect.core.health.ReasonCode
import com.davils.kontinuity.core.Environment
import com.davils.kontinuity.core.environment
import com.davils.kore.core.failure.isolated
import com.davils.kore.kheck.info
import io.ktor.client.HttpClient
import io.ktor.client.engine.HttpClientEngine
import kotlin.time.Duration

/**
 * The client of an S3 service; made with [client].
 *
 * A client holds a pool of connections and is meant to be shared: every function is safe to call from several
 * coroutines at once. It signs every attempt of a call anew, retries and protects calls through kontinuity, never
 * follows a redirect, logs through the logger of its configuration and reports its health. Close it when it is no
 * longer needed; [drain] first lets running calls end.
 *
 * @property configuration the configuration.
 * @since 1.0.0
 */
public class Client internal constructor(
    public val configuration: ClientConfiguration,
    engine: HttpClientEngine?,
) : HealthIndicator, AutoCloseable {
    private val http: HttpClient = Transports.connected(engine, configuration)

    private val api: ApiClient = apiClient(http) {
        name = configuration.name
        maxResponseBytes = configuration.maxResponseBytes
        timeout = Timeout(
            request = configuration.requestTimeout,
            connect = configuration.connectTimeout,
            socket = configuration.socketTimeout,
        )
        isDefaultResilience = false
        isDefaultProtection = false
        destinations = destinationPolicy {
            schemes = setOf(configuration.endpoint.scheme.value)
            arePrivateNetworksAllowed = !configuration.endpoint.isAws
        }
        meters = configuration.meters
        tracer = configuration.tracer
        events = configuration.events
    }

    private val guard = Guard(configuration.name, configuration.resilience, resilienceEnvironment())

    private val lifecycle = Lifecycle()

    private val executor = Executor(
        configuration = configuration,
        api = api,
        guard = guard,
        lifecycle = lifecycle,
        logger = configuration.logger,
    )

    /**
     * The buckets of the account.
     *
     * @since 1.0.0
     */
    public val buckets: Buckets = Buckets(executor, configuration)

    /**
     * The directory buckets of S3 Express One Zone.
     *
     * @since 1.0.0
     */
    public val directoryBuckets: DirectoryBuckets = DirectoryBuckets(executor)

    /**
     * The answers of S3 Object Lambda functions.
     *
     * @since 1.0.0
     */
    public val objectLambda: ObjectLambda = ObjectLambda(executor, configuration)

    /**
     * The bucket [name] and what lives in it. Nothing is sent until a call is made.
     *
     * @param name the bucket.
     * @return the bucket.
     * @since 1.0.0
     */
    public fun bucket(name: BucketName): Bucket = Bucket(name, executor)

    /**
     * Refuses new calls with `Failure.Rejected` of kind `draining` and waits until the running calls have ended.
     *
     * @param timeout how long to wait at most.
     * @return whether every call ended in time.
     * @since 1.0.0
     */
    public suspend fun drain(timeout: Duration): Boolean {
        val isDrained = lifecycle.drain(timeout)
        isolated {
            configuration.logger.info {
                field(name = "client", value = configuration.name)
                field(name = "drained", value = isDrained.toString())
                "drained the S3 client"
            }
        }
        return isDrained
    }

    /**
     * The health of the client: down once it drains or is closed, degraded while its circuit breaker refuses calls,
     * up otherwise.
     *
     * @return the health.
     * @since 1.0.0
     */
    override suspend fun check(): Health {
        if (!lifecycle.isOpen) return Health.down(ReasonCode.Reported)
        val breaker = guard.breaker
        val isRefusing = breaker != null && !breaker.state.isPermitting
        return Health.degraded(ReasonCode.StateMatched).takeIf { isRefusing } ?: Health.Up
    }

    /**
     * Closes the client and its connections; running calls fail and every later call fails with `Failure.Closed`.
     * Closing twice does nothing.
     *
     * @since 1.0.0
     */
    override fun close() {
        if (!lifecycle.close()) return
        http.close()
        isolated {
            configuration.logger.info {
                field(name = "client", value = configuration.name)
                "closed the S3 client"
            }
        }
    }

    override fun toString(): String = "Client(${configuration.name}, ${configuration.endpoint})"

    private fun resilienceEnvironment(): Environment = environment {
        tracer = configuration.tracer
        configuration.meters?.let { registry -> meters(registry) }
        configuration.events?.let { bus -> events(bus) }
        logging { logger = configuration.logger }
    }
}

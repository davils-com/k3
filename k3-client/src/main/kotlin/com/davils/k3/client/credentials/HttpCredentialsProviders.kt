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

package com.davils.k3.client.credentials

import com.davils.k3.auth.credentials.CredentialsProvider
import com.davils.k3.auth.credentials.cachedCredentials
import com.davils.k3.client.internal.credentials.ContainerProvider
import com.davils.k3.client.internal.credentials.ContainerTarget
import com.davils.k3.client.internal.credentials.CredentialsTransport
import com.davils.k3.client.internal.credentials.InstanceProvider
import com.davils.k3.client.internal.credentials.RoleProvider
import com.davils.k3.core.endpoint.Endpoint
import com.davils.kapi.runtime.core.destination.DestinationPolicy
import com.davils.kapi.runtime.core.destination.destinationPolicy
import com.davils.kore.kheck.Logger
import io.ktor.client.engine.HttpClientEngine
import kotlin.time.Clock
import kotlin.time.Duration

private const val HTTP: String = "http"
private const val HTTPS: String = "https"

/**
 * Describes the credentials of a role of AWS IAM, assumed through STS with `AssumeRole` or
 * `AssumeRoleWithWebIdentity`.
 *
 * ```kotlin
 * val credentials = assumeRole {
 *     roleArn = "arn:aws:iam::123456789012:role/reader"
 *     identity = RoleIdentity.Credentials(environmentCredentials())
 * }
 * ```
 *
 * @param configure describes the role.
 * @return the credentials; nothing is sent before the first [HttpCredentials.resolve].
 * @throws com.davils.kore.core.validation.report.ValidationException if the description has errors.
 * @since 1.0.0
 */
public fun assumeRole(configure: RoleBuilder.() -> Unit): HttpCredentials = assumeRole(engine = null, configure)

/**
 * Describes the credentials of the role of the EC2 instance the process runs on, read through IMDSv2.
 *
 * @param configure describes the instance metadata service.
 * @return the credentials; nothing is sent before the first [HttpCredentials.resolve].
 * @throws com.davils.kore.core.validation.report.ValidationException if the description has errors.
 * @since 1.0.0
 */
public fun instanceCredentials(configure: InstanceBuilder.() -> Unit = {}): HttpCredentials =
    instanceCredentials(engine = null, configure)

/**
 * Describes the credentials the runtime of a container serves, as ECS and EKS Pod Identity do. Only `https` or one of
 * the addresses the runtimes of AWS use is accepted as the endpoint; without one the credentials resolve to a
 * failure, so they fit into a chain.
 *
 * @param configure describes where the variables of the runtime come from.
 * @return the credentials; nothing is sent before the first [HttpCredentials.resolve].
 * @throws com.davils.kore.core.validation.report.ValidationException if the description has errors.
 * @since 1.0.0
 */
public fun containerCredentials(configure: ContainerBuilder.() -> Unit = {}): HttpCredentials =
    containerCredentials(engine = null, configure)

internal fun assumeRole(engine: HttpClientEngine?, configure: RoleBuilder.() -> Unit): HttpCredentials {
    val builder = RoleBuilder()
    builder.configure()
    val configuration = builder.build()
    val endpoint = configuration.endpoint
    val transport = CredentialsTransport(
        name = "STS",
        engine = engine,
        tls = configuration.tls,
        timeout = configuration.timeout,
        destinations = destinationPolicy {
            schemes = setOf(endpoint.scheme.value)
            arePrivateNetworksAllowed = !endpoint.isAws
        },
    )
    val provider = RoleProvider(configuration, transport)
    return HttpCredentials(
        name = "sts",
        provider = cached(
            provider = provider,
            clock = configuration.clock,
            refreshBefore = configuration.refreshBefore,
            logger = configuration.logger,
        ),
        transport = transport,
    )
}

internal fun instanceCredentials(engine: HttpClientEngine?, configure: InstanceBuilder.() -> Unit): HttpCredentials {
    val builder = InstanceBuilder()
    builder.configure()
    val configuration = builder.build()
    val transport = CredentialsTransport(
        name = "the instance metadata service",
        engine = engine,
        tls = null,
        timeout = configuration.timeout,
        destinations = listed(configuration.endpoint),
    )
    val provider = InstanceProvider(configuration, transport)
    return HttpCredentials(
        name = "imds",
        provider = cached(
            provider = provider,
            clock = configuration.clock,
            refreshBefore = configuration.refreshBefore,
            logger = configuration.logger,
        ),
        transport = transport,
    )
}

internal fun containerCredentials(engine: HttpClientEngine?, configure: ContainerBuilder.() -> Unit): HttpCredentials {
    val builder = ContainerBuilder()
    builder.configure()
    val configuration = builder.build()
    val target = ContainerTarget.of(configuration.environment)
    val transport = CredentialsTransport(
        name = "the container credentials endpoint",
        engine = engine,
        tls = configuration.tls,
        timeout = configuration.timeout,
        destinations = target?.let { found -> listed(found.endpoint) } ?: destinationPolicy(),
    )
    val provider = ContainerProvider(configuration, target, transport)
    return HttpCredentials(
        name = "container",
        provider = cached(
            provider = provider,
            clock = configuration.clock,
            refreshBefore = configuration.refreshBefore,
            logger = configuration.logger,
        ),
        transport = transport,
    )
}

private fun listed(endpoint: Endpoint): DestinationPolicy = destinationPolicy {
    schemes = setOf(HTTP, HTTPS)
    hosts = setOf(endpoint.host.removePrefix("[").removeSuffix("]"))
}

private fun cached(
    provider: CredentialsProvider,
    clock: Clock,
    refreshBefore: Duration,
    logger: Logger,
): CredentialsProvider = cachedCredentials(
    provider = provider,
    clock = clock,
    refreshBefore = refreshBefore,
    logger = logger,
)

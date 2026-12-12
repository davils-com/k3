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

@file:OptIn(DavilsInternal::class)

package com.davils.k3.client

import com.davils.k3.auth.credentials.CredentialsProvider
import com.davils.k3.client.internal.validation.identifier
import com.davils.k3.client.internal.validation.positive
import com.davils.k3.client.internal.validation.within
import com.davils.k3.core.endpoint.Addressing
import com.davils.k3.core.endpoint.Endpoint
import com.davils.k3.core.model.Region
import com.davils.kollect.core.MeterRegistry
import com.davils.kollect.core.trace.Tracer
import com.davils.konfetti.core.EventBus
import com.davils.konnect.internetprotocol.address.IpAddress
import com.davils.kore.core.annotation.DavilsInternal
import com.davils.kore.core.validation.Validatable
import com.davils.kore.core.validation.ValidationScope
import com.davils.kore.kheck.Logger
import com.davils.krypt.tls.TlsContext
import com.davils.krypt.tls.TlsRole
import kotlin.time.Clock
import kotlin.time.Duration

private const val LOCALHOST: String = "localhost"
private const val IPV6_OPEN: String = "["
private const val IPV6_CLOSE: String = "]"
private const val MAX_RESPONSE_BYTES: Long = 2L * 1_024 * 1_024 * 1_024

/**
 * The configuration of a [Client], built with [ClientBuilder]; see there for the details of every property.
 *
 * @since 1.0.0
 */
public class ClientConfiguration internal constructor(builder: ClientBuilder) : Validatable {
    /**
     * The name of the client in meters, spans, events and log records.
     *
     * @since 1.0.0
     */
    public val name: String = builder.name

    /**
     * The region requests are signed for.
     *
     * @since 1.0.0
     */
    public val region: Region = builder.region

    /**
     * The S3 service: the endpoint of the builder, or S3 on AWS in [region].
     *
     * @since 1.0.0
     */
    public val endpoint: Endpoint = builder.endpoint ?: Endpoint.aws(region)

    /**
     * Where the credentials of every request come from.
     *
     * @since 1.0.0
     */
    public val credentials: CredentialsProvider? = builder.credentials

    /**
     * How buckets are named in requests.
     *
     * @since 1.0.0
     */
    public val addressing: Addressing = builder.addressing

    /**
     * The TLS context of every connection, or `null` for a plain endpoint.
     *
     * @since 1.0.0
     */
    public val tls: TlsContext? = builder.tls

    /**
     * Whether a plain `http` endpoint on a loopback address is allowed.
     *
     * @since 1.0.0
     */
    public val isPlainHttpAllowed: Boolean = builder.isPlainHttpAllowed

    /**
     * Whether a plain `http` endpoint on any host is allowed.
     *
     * @since 1.0.0
     */
    public val isRemotePlainHttpAllowed: Boolean = builder.isRemotePlainHttpAllowed

    /**
     * How long a connection may take to open.
     *
     * @since 1.0.0
     */
    public val connectTimeout: Duration = builder.connectTimeout

    /**
     * How long a connection may stay silent.
     *
     * @since 1.0.0
     */
    public val socketTimeout: Duration = builder.socketTimeout

    /**
     * How long one attempt of a call whose answer is read whole may take.
     *
     * @since 1.0.0
     */
    public val requestTimeout: Duration = builder.requestTimeout

    /**
     * The most bytes an answer read whole may hold.
     *
     * @since 1.0.0
     */
    public val maxResponseBytes: Long = builder.maxResponseBytes

    /**
     * The clock requests are signed with.
     *
     * @since 1.0.0
     */
    public val clock: Clock = builder.clock

    /**
     * The logger of the client.
     *
     * @since 1.0.0
     */
    public val logger: Logger = builder.logger

    /**
     * The registry of the meters, or `null`.
     *
     * @since 1.0.0
     */
    public val meters: MeterRegistry? = builder.meters

    /**
     * The tracer of the spans.
     *
     * @since 1.0.0
     */
    public val tracer: Tracer = builder.tracer

    /**
     * The bus of the events, or `null`.
     *
     * @since 1.0.0
     */
    public val events: EventBus? = builder.events

    /**
     * How calls are tried and protected.
     *
     * @since 1.0.0
     */
    public val resilience: ResilienceConfiguration = builder.resilience

    /**
     * Whether the endpoint is a loopback address or `localhost`.
     *
     * @since 1.0.0
     */
    public val isLoopback: Boolean
        get() {
            val host = endpoint.host
            val literal = host.removePrefix(IPV6_OPEN).removeSuffix(IPV6_CLOSE)
            return host == LOCALHOST || IpAddress.parseOrNull(literal)?.isLoopback == true
        }

    override fun ValidationScope.validate() {
        identifier(::name, name)
        positive(::connectTimeout, connectTimeout)
        positive(::socketTimeout, socketTimeout)
        positive(::requestTimeout, requestTimeout)
        within(::maxResponseBytes, maxResponseBytes, 1L..MAX_RESPONSE_BYTES)
        if (credentials == null) fail(::credentials, "is required", ViolationCodes.CREDENTIALS_REQUIRED)
        if (endpoint.isSecure) return secured(tls)
        plain()
    }

    override fun toString(): String =
        "ClientConfiguration(name=$name, endpoint=$endpoint, region=${region.value}, addressing=$addressing)"

    private fun ValidationScope.plain() {
        if (tls != null) fail(::tls, "is set for a plain http endpoint", ViolationCodes.TLS_MISMATCH)
        val isAllowed = isPlainHttpAllowed && (isLoopback || isRemotePlainHttpAllowed)
        if (isAllowed) return
        fail(
            ::endpoint,
            "must be https unless plain http is allowed, and for a remote host allowed explicitly as well",
            ViolationCodes.PLAIN_HTTP,
        )
    }

    private fun ValidationScope.secured(context: TlsContext?) {
        if (context == null) {
            fail(::tls, "is required for an https endpoint", ViolationCodes.TLS_REQUIRED)
            return
        }
        val settings = context.configuration
        if (settings.role != TlsRole.Client) {
            fail(::tls, "must be a context of the client role", ViolationCodes.TLS_MISMATCH)
        }
        if (settings.serverName != null) {
            fail(::tls, "must not pin a server name, which differs per bucket", ViolationCodes.TLS_MISMATCH)
        }
        if (!settings.isHostnameVerified) {
            fail(::tls, "must verify the name of the server", ViolationCodes.TLS_UNVERIFIED)
        }
        if (!settings.trust.isSystemIncluded) return
        fail(
            ::tls,
            "must not trust the trust store of the JDK, which lives on the file system",
            ViolationCodes.SYSTEM_TRUST,
        )
    }
}

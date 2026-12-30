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

import com.davils.k3.auth.credentials.CredentialsProvider
import com.davils.k3.core.endpoint.Addressing
import com.davils.k3.core.endpoint.Endpoint
import com.davils.k3.core.model.Region
import com.davils.kollect.core.MeterRegistry
import com.davils.kollect.core.trace.Tracer
import com.davils.konfetti.core.EventBus
import com.davils.kore.core.annotation.DavilsDsl
import com.davils.kore.core.dsl.ValidatingBuilder
import com.davils.kore.kheck.Logger
import com.davils.krypt.tls.TlsContext
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

/**
 * Builds the [ClientConfiguration] of a [Client]; see [client].
 *
 * Every problem of a configuration is reported at once when it is built. A builder is not thread safe and is used
 * once.
 *
 * @since 1.0.0
 */
@DavilsDsl
public class ClientBuilder internal constructor() : ValidatingBuilder<ClientConfiguration>() {
    override val subject: String get() = "client"

    internal var resilience: ResilienceConfiguration = ResilienceBuilder().build()

    /**
     * The name of the client in meters, spans, events and log records.
     *
     * @since 1.0.0
     */
    public var name: String = DEFAULT_NAME
        set(value) {
            checkOpen()
            field = value
        }

    /**
     * The region requests are signed for, and of the AWS endpoint when [endpoint] is `null`.
     *
     * @since 1.0.0
     */
    public var region: Region = Region.UsEast1
        set(value) {
            checkOpen()
            field = value
        }

    /**
     * The S3 service, or `null` for S3 on AWS in [region].
     *
     * @since 1.0.0
     */
    public var endpoint: Endpoint? = null
        set(value) {
            checkOpen()
            field = value
        }

    /**
     * Where the credentials of every request come from; required. Wrap a provider that fetches credentials in
     * `cachedCredentials` so that they are not fetched for every request.
     *
     * @since 1.0.0
     */
    public var credentials: CredentialsProvider? = null
        set(value) {
            checkOpen()
            field = value
        }

    /**
     * How buckets are named in requests.
     *
     * @since 1.0.0
     */
    public var addressing: Addressing = Addressing.Auto
        set(value) {
            checkOpen()
            field = value
        }

    /**
     * The TLS context of every connection to an `https` endpoint; required for one. It must be a client context that
     * verifies the name of the server, pins no server name and does not trust the trust store of the JDK.
     *
     * Every connection offers exactly the groups and signature schemes of the context. By default krypt names only
     * hybrid post-quantum groups, so a server that supports none of them is refused with a failure of TLS; only the
     * application can name classical groups, through `namedGroups` of its context.
     *
     * @since 1.0.0
     */
    public var tls: TlsContext? = null
        set(value) {
            checkOpen()
            field = value
        }

    /**
     * Whether a plain `http` endpoint on a loopback address is allowed, for a server running next to the
     * application.
     *
     * @since 1.0.0
     */
    public var isPlainHttpAllowed: Boolean = false
        set(value) {
            checkOpen()
            field = value
        }

    /**
     * Whether a plain `http` endpoint is allowed on any host as well, which sends signatures, metadata and the content
     * of objects readable to the network; needs [isPlainHttpAllowed].
     *
     * @since 1.0.0
     */
    public var isRemotePlainHttpAllowed: Boolean = false
        set(value) {
            checkOpen()
            field = value
        }

    /**
     * How long a connection may take to open.
     *
     * @since 1.0.0
     */
    public var connectTimeout: Duration = 10.seconds
        set(value) {
            checkOpen()
            field = value
        }

    /**
     * How long a connection may stay silent while a request or an answer is under way. A silent server ends the call
     * with a `Failure.Transport` that is a timeout; a request without a body waits for the head of its answer at most
     * this long and [connectTimeout] together.
     *
     * @since 1.0.0
     */
    public var socketTimeout: Duration = 1.minutes
        set(value) {
            checkOpen()
            field = value
        }

    /**
     * How long one attempt of a call whose answer is read whole may take.
     *
     * @since 1.0.0
     */
    public var requestTimeout: Duration = 15.minutes
        set(value) {
            checkOpen()
            field = value
        }

    /**
     * The most bytes an answer read whole may hold: a document of S3 or the content of an object read with `get`;
     * 1 byte to 2 GiB. A larger answer fails with `Failure.TooLarge`; read large objects as a stream.
     *
     * @since 1.0.0
     */
    public var maxResponseBytes: Long = DEFAULT_RESPONSE_BYTES
        set(value) {
            checkOpen()
            field = value
        }

    /**
     * The clock requests are signed with; the client corrects it by the offset S3 reports when it refuses a request
     * as too far off in time.
     *
     * @since 1.0.0
     */
    public var clock: Clock = Clock.System
        set(value) {
            checkOpen()
            field = value
        }

    /**
     * The logger of the client. Records never carry a secret, a signature, metadata or the content of an object.
     *
     * @since 1.0.0
     */
    public var logger: Logger = Logger.None
        set(value) {
            checkOpen()
            field = value
        }

    /**
     * The registry of the meters of the transport and of the resilience, or `null` for none.
     *
     * @since 1.0.0
     */
    public var meters: MeterRegistry? = null
        set(value) {
            checkOpen()
            field = value
        }

    /**
     * The tracer of the spans of every call.
     *
     * @since 1.0.0
     */
    public var tracer: Tracer = Tracer.None
        set(value) {
            checkOpen()
            field = value
        }

    /**
     * The bus the events of the transport and of the resilience are published on, or `null` for none.
     *
     * @since 1.0.0
     */
    public var events: EventBus? = null
        set(value) {
            checkOpen()
            field = value
        }

    /**
     * Configures how calls are tried and protected.
     *
     * @param configure the configuration.
     * @since 1.0.0
     */
    public fun resilience(configure: ResilienceBuilder.() -> Unit) {
        resilience = nested(ResilienceBuilder(), ::resilience, configure) ?: return
    }

    override fun assemble(): ClientConfiguration = ClientConfiguration(this)

    /**
     * The defaults of a client configuration.
     *
     * @since 1.0.0
     */
    public companion object {
        /**
         * The default name, `s3`.
         *
         * @since 1.0.0
         */
        public const val DEFAULT_NAME: String = "s3"

        /**
         * The default limit of an answer read whole, 64 MiB.
         *
         * @since 1.0.0
         */
        public const val DEFAULT_RESPONSE_BYTES: Long = 64L * 1_024 * 1_024
    }
}

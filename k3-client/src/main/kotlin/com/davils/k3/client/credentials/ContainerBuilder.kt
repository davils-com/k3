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

import com.davils.knot.environment.Environment
import com.davils.kore.core.annotation.DavilsDsl
import com.davils.kore.core.dsl.ValidatingBuilder
import com.davils.kore.kheck.Logger
import com.davils.krypt.tls.TlsContext
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

/**
 * Describes the credentials of a container of ECS, EKS Pod Identity or a compatible runtime, served over HTTP.
 *
 * @since 1.0.0
 */
@DavilsDsl
public class ContainerBuilder internal constructor() : ValidatingBuilder<ContainerConfiguration>() {
    override val subject: String get() = "container credentials"

    /**
     * Where `AWS_CONTAINER_CREDENTIALS_FULL_URI`, `AWS_CONTAINER_CREDENTIALS_RELATIVE_URI` and
     * `AWS_CONTAINER_AUTHORIZATION_TOKEN` are read from.
     *
     * @since 1.0.0
     */
    public var environment: Environment = Environment.SYSTEM
        set(value) {
            checkOpen()
            field = value
        }

    /**
     * The authorization token, such as the one `AWS_CONTAINER_AUTHORIZATION_TOKEN_FILE` names, or `null` for the
     * value of `AWS_CONTAINER_AUTHORIZATION_TOKEN`.
     *
     * @since 1.0.0
     */
    public var authorization: TokenSource? = null
        set(value) {
            checkOpen()
            field = value
        }

    /**
     * The TLS context of the connections, or `null` for the trust of the JVM.
     *
     * @since 1.0.0
     */
    public var tls: TlsContext? = null
        set(value) {
            checkOpen()
            field = value
        }

    /**
     * How long one exchange may take in all.
     *
     * @since 1.0.0
     */
    public var timeout: Duration = 2.seconds
        set(value) {
            checkOpen()
            field = value
        }

    /**
     * The clock that decides when the credentials are refreshed.
     *
     * @since 1.0.0
     */
    public var clock: Clock = Clock.System
        set(value) {
            checkOpen()
            field = value
        }

    /**
     * How long before they expire the credentials are refreshed.
     *
     * @since 1.0.0
     */
    public var refreshBefore: Duration = 5.minutes
        set(value) {
            checkOpen()
            field = value
        }

    /**
     * The logger of refreshes; it never sees a secret.
     *
     * @since 1.0.0
     */
    public var logger: Logger = Logger.None
        set(value) {
            checkOpen()
            field = value
        }

    override fun assemble(): ContainerConfiguration = ContainerConfiguration(this)
}

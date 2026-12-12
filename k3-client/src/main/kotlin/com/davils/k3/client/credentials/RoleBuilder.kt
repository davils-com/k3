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

import com.davils.k3.core.endpoint.Endpoint
import com.davils.k3.core.model.Region
import com.davils.kore.core.annotation.DavilsDsl
import com.davils.kore.core.dsl.ValidatingBuilder
import com.davils.kore.kheck.Logger
import com.davils.krypt.tls.TlsContext
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

/**
 * Describes the credentials of a role of AWS IAM, assumed through STS.
 *
 * @since 1.0.0
 */
@DavilsDsl
public class RoleBuilder internal constructor() : ValidatingBuilder<RoleConfiguration>() {
    override val subject: String get() = "role"

    /**
     * The ARN of the role, such as `arn:aws:iam::123456789012:role/reader`; required.
     *
     * @since 1.0.0
     */
    public var roleArn: String? = null
        set(value) {
            checkOpen()
            field = value
        }

    /**
     * Who assumes the role; required.
     *
     * @since 1.0.0
     */
    public var identity: RoleIdentity? = null
        set(value) {
            checkOpen()
            field = value
        }

    /**
     * The name of the session, 2 to 64 letters, digits and `+=,.@_-`.
     *
     * @since 1.0.0
     */
    public var sessionName: String = "k3"
        set(value) {
            checkOpen()
            field = value
        }

    /**
     * How long the credentials last, from 15 minutes to 12 hours.
     *
     * @since 1.0.0
     */
    public var duration: Duration = 1.hours
        set(value) {
            checkOpen()
            field = value
        }

    /**
     * The external id the trust policy of the role demands, or `null`.
     *
     * @since 1.0.0
     */
    public var externalId: String? = null
        set(value) {
            checkOpen()
            field = value
        }

    /**
     * The region of STS.
     *
     * @since 1.0.0
     */
    public var region: Region = Region.UsEast1
        set(value) {
            checkOpen()
            field = value
        }

    /**
     * The endpoint of STS, or `null` for the regional endpoint of AWS.
     *
     * @since 1.0.0
     */
    public var endpoint: Endpoint? = null
        set(value) {
            checkOpen()
            field = value
        }

    /**
     * Whether an endpoint without TLS is allowed, for a test service only.
     *
     * @since 1.0.0
     */
    public var isPlainHttpAllowed: Boolean = false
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
    public var timeout: Duration = 10.seconds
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

    override fun assemble(): RoleConfiguration = RoleConfiguration(this)
}

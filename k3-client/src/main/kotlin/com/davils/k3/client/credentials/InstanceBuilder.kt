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

import com.davils.k3.client.internal.credentials.MetadataEndpoints
import com.davils.k3.core.endpoint.Endpoint
import com.davils.kore.core.annotation.DavilsDsl
import com.davils.kore.core.dsl.ValidatingBuilder
import com.davils.kore.kheck.Logger
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

/**
 * Describes the credentials of the role of an EC2 instance, read through IMDSv2.
 *
 * @since 1.0.0
 */
@DavilsDsl
public class InstanceBuilder internal constructor() : ValidatingBuilder<InstanceConfiguration>() {
    override val subject: String get() = "instance credentials"

    /**
     * The endpoint of the instance metadata service, such as `http://[fd00:ec2::254]` in an IPv6 network.
     *
     * @since 1.0.0
     */
    public var endpoint: Endpoint = MetadataEndpoints.instance
        set(value) {
            checkOpen()
            field = value
        }

    /**
     * How long a session token of IMDSv2 lasts, from 1 second to 6 hours.
     *
     * @since 1.0.0
     */
    public var tokenLifetime: Duration = 6.hours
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

    override fun assemble(): InstanceConfiguration = InstanceConfiguration(this)
}

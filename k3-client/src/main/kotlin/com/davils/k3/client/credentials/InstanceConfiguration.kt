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

package com.davils.k3.client.credentials

import com.davils.k3.client.ViolationCodes
import com.davils.k3.client.internal.Descriptions
import com.davils.k3.client.internal.validation.positive
import com.davils.k3.core.endpoint.Endpoint
import com.davils.kore.core.annotation.DavilsInternal
import com.davils.kore.core.validation.Validatable
import com.davils.kore.core.validation.ValidationScope
import com.davils.kore.kheck.Logger
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.seconds

private val LIFETIMES: ClosedRange<Duration> = 1.seconds..6.hours

/**
 * The credentials of the role of an EC2 instance, as an [InstanceBuilder] describes them.
 *
 * @since 1.0.0
 */
public class InstanceConfiguration internal constructor(builder: InstanceBuilder) : Validatable {
    /**
     * The endpoint of the instance metadata service.
     *
     * @since 1.0.0
     */
    public val endpoint: Endpoint = builder.endpoint

    /**
     * How long a session token of IMDSv2 lasts.
     *
     * @since 1.0.0
     */
    public val tokenLifetime: Duration = builder.tokenLifetime

    /**
     * How long one exchange may take.
     *
     * @since 1.0.0
     */
    public val timeout: Duration = builder.timeout

    /**
     * The clock of refreshes.
     *
     * @since 1.0.0
     */
    public val clock: Clock = builder.clock

    /**
     * How long before they expire the credentials are refreshed.
     *
     * @since 1.0.0
     */
    public val refreshBefore: Duration = builder.refreshBefore

    /**
     * The logger of refreshes.
     *
     * @since 1.0.0
     */
    public val logger: Logger = builder.logger

    override fun ValidationScope.validate() {
        positive(::timeout, timeout)
        positive(::refreshBefore, refreshBefore)
        if (tokenLifetime !in LIFETIMES) {
            fail(::tokenLifetime, "must be from 1 second to 6 hours", ViolationCodes.INVALID_DURATION)
        }
    }

    override fun toString(): String = Descriptions.describe(
        "InstanceConfiguration",
        "endpoint" to endpoint,
        "tokenLifetime" to tokenLifetime,
    )
}

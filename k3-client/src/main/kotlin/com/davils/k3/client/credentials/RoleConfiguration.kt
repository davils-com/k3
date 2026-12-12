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
import com.davils.k3.client.internal.credentials.MetadataEndpoints
import com.davils.k3.client.internal.validation.positive
import com.davils.k3.core.endpoint.Endpoint
import com.davils.k3.core.model.Region
import com.davils.kore.core.annotation.DavilsInternal
import com.davils.kore.core.validation.Validatable
import com.davils.kore.core.validation.ValidationScope
import com.davils.kore.kheck.Logger
import com.davils.krypt.tls.TlsContext
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes

private val roleArnPattern: Regex = Regex("arn:[a-z-]{1,32}:iam::\\d{12}:role/[\\w+=,.@/-]{1,512}")
private val sessionNamePattern: Regex = Regex("[\\w+=,.@-]{2,64}")
private val externalIdPattern: Regex = Regex("[\\w+=,.@:/-]{2,1224}")
private val DURATIONS: ClosedRange<Duration> = 15.minutes..12.hours

/**
 * The credentials of a role of AWS IAM, assumed through STS, as a [RoleBuilder] describes them.
 *
 * @since 1.0.0
 */
public class RoleConfiguration internal constructor(builder: RoleBuilder) : Validatable {
    /**
     * The ARN of the role.
     *
     * @since 1.0.0
     */
    public val roleArn: String? = builder.roleArn

    /**
     * Who assumes the role.
     *
     * @since 1.0.0
     */
    public val identity: RoleIdentity? = builder.identity

    /**
     * The name of the session.
     *
     * @since 1.0.0
     */
    public val sessionName: String = builder.sessionName

    /**
     * How long the credentials last.
     *
     * @since 1.0.0
     */
    public val duration: Duration = builder.duration

    /**
     * The external id, or `null`.
     *
     * @since 1.0.0
     */
    public val externalId: String? = builder.externalId

    /**
     * The region of STS.
     *
     * @since 1.0.0
     */
    public val region: Region = builder.region

    /**
     * The endpoint of STS.
     *
     * @since 1.0.0
     */
    public val endpoint: Endpoint = builder.endpoint ?: MetadataEndpoints.sts(builder.region)

    /**
     * Whether an endpoint without TLS is allowed.
     *
     * @since 1.0.0
     */
    public val isPlainHttpAllowed: Boolean = builder.isPlainHttpAllowed

    /**
     * The TLS context, or `null` for the trust of the JVM.
     *
     * @since 1.0.0
     */
    public val tls: TlsContext? = builder.tls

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
        if (roleArn == null || identity == null) {
            fail(::roleArn, "and an identity are required", ViolationCodes.ROLE_REQUIRED)
        }
        if (roleArn?.let(roleArnPattern::matches) == false) {
            fail(::roleArn, "is no ARN of a role", ViolationCodes.INVALID_ROLE)
        }
        if (!sessionNamePattern.matches(sessionName)) {
            fail(::sessionName, "must be 2 to 64 letters, digits and +=,.@_-", ViolationCodes.INVALID_ROLE)
        }
        if (externalId?.let(externalIdPattern::matches) == false) {
            fail(::externalId, "must be 2 to 1224 letters, digits and +=,.@:/_-", ViolationCodes.INVALID_ROLE)
        }
        if (duration !in DURATIONS) {
            fail(::duration, "must be from 15 minutes to 12 hours", ViolationCodes.INVALID_DURATION)
        }
        if (!endpoint.isSecure && !isPlainHttpAllowed) {
            fail(::endpoint, "must use TLS unless plain http is allowed", ViolationCodes.PLAIN_HTTP)
        }
    }

    override fun toString(): String = Descriptions.describe(
        "RoleConfiguration",
        "roleArn" to roleArn,
        "sessionName" to sessionName,
        "duration" to duration,
        "endpoint" to endpoint,
    )
}

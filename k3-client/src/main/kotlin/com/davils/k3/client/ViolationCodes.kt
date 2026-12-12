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

import com.davils.kore.core.validation.violation.ViolationCode

/**
 * The stable codes of the violations a configuration of the client reports.
 *
 * @since 1.0.0
 */
public object ViolationCodes {
    /**
     * A name is no valid instance name.
     *
     * @since 1.0.0
     */
    public val INVALID_NAME: ViolationCode = ViolationCode("k3.invalid-name")

    /**
     * A duration is not positive or not finite.
     *
     * @since 1.0.0
     */
    public val INVALID_DURATION: ViolationCode = ViolationCode("k3.invalid-duration")

    /**
     * A size or a count lies outside its range.
     *
     * @since 1.0.0
     */
    public val INVALID_SIZE: ViolationCode = ViolationCode("k3.invalid-size")

    /**
     * No credentials provider was set.
     *
     * @since 1.0.0
     */
    public val CREDENTIALS_REQUIRED: ViolationCode = ViolationCode("k3.credentials-required")

    /**
     * An `https` endpoint has no TLS context.
     *
     * @since 1.0.0
     */
    public val TLS_REQUIRED: ViolationCode = ViolationCode("k3.tls-required")

    /**
     * The TLS context does not fit the client: it is no client context, pins a server name or is set for a plain
     * endpoint.
     *
     * @since 1.0.0
     */
    public val TLS_MISMATCH: ViolationCode = ViolationCode("k3.tls-mismatch")

    /**
     * The TLS context does not verify the name of the server.
     *
     * @since 1.0.0
     */
    public val TLS_UNVERIFIED: ViolationCode = ViolationCode("k3.tls-unverified")

    /**
     * The TLS context trusts the trust store of the JDK.
     *
     * @since 1.0.0
     */
    public val SYSTEM_TRUST: ViolationCode = ViolationCode("k3.system-trust")

    /**
     * A plain `http` endpoint was not allowed explicitly, or is not a loopback address and was not allowed for remote
     * hosts.
     *
     * @since 1.0.0
     */
    public val PLAIN_HTTP: ViolationCode = ViolationCode("k3.plain-http")

    /**
     * A role to assume, or the identity to assume it with, is missing.
     *
     * @since 1.0.0
     */
    public val ROLE_REQUIRED: ViolationCode = ViolationCode("k3.role-required")

    /**
     * A role, its session name or its external id has a shape STS refuses.
     *
     * @since 1.0.0
     */
    public val INVALID_ROLE: ViolationCode = ViolationCode("k3.invalid-role")
}

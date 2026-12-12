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

import com.davils.k3.client.internal.validation.positive
import com.davils.knot.environment.Environment
import com.davils.kore.core.annotation.DavilsInternal
import com.davils.kore.core.validation.Validatable
import com.davils.kore.core.validation.ValidationScope
import com.davils.kore.kheck.Logger
import com.davils.krypt.tls.TlsContext
import kotlin.time.Clock
import kotlin.time.Duration

/**
 * The credentials of a container, as a [ContainerBuilder] describes them.
 *
 * @since 1.0.0
 */
public class ContainerConfiguration internal constructor(builder: ContainerBuilder) : Validatable {
    /**
     * Where the variables of the runtime are read from.
     *
     * @since 1.0.0
     */
    public val environment: Environment = builder.environment

    /**
     * The source of the authorization token, or `null` for the environment.
     *
     * @since 1.0.0
     */
    public val authorization: TokenSource? = builder.authorization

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
    }

    override fun toString(): String = "ContainerConfiguration(timeout=$timeout)"
}

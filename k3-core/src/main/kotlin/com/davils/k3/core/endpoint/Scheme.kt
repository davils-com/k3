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

package com.davils.k3.core.endpoint

import com.davils.konnect.core.port.Port

private const val HTTP_PORT: Int = 80
private const val HTTPS_PORT: Int = 443

/**
 * The scheme of an endpoint.
 *
 * @property value the scheme as a URL writes it.
 * @property defaultPort the port the scheme implies.
 * @since 1.0.0
 */
public enum class Scheme(public val value: String, public val defaultPort: Port) {
    /**
     * Plain HTTP, which a client accepts only with an explicit opt-in.
     *
     * @since 1.0.0
     */
    Http(value = "http", defaultPort = Port(HTTP_PORT)),

    /**
     * HTTP over TLS.
     *
     * @since 1.0.0
     */
    Https(value = "https", defaultPort = Port(HTTPS_PORT)),
}

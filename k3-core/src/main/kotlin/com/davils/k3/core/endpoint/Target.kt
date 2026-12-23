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

/**
 * Where one request goes: the scheme, host, port and encoded path an endpoint makes for a bucket and a key.
 *
 * @property scheme the scheme.
 * @property host the host in lower case; an IPv6 address keeps its brackets.
 * @property port the port, or `null` for the default port of [scheme].
 * @property path the encoded path, starting with `/`.
 * @since 1.0.0
 */
public class Target internal constructor(
    public val scheme: Scheme,
    public val host: String,
    public val port: Port?,
    public val path: String,
) {
    /**
     * The authority as the `Host` header carries it: the host, and the port if it is not the default.
     *
     * @since 1.0.0
     */
    public val authority: String
        get() {
            val explicit = port ?: return host
            return "$host:${explicit.value}"
        }

    /**
     * The URL of this target.
     *
     * @param query the encoded query without `?`, or an empty text for none.
     * @return the URL.
     * @since 1.0.0
     */
    public fun url(query: String = ""): String {
        val base = "${scheme.value}://$authority$path"
        return base.takeIf { query.isEmpty() } ?: "$base?$query"
    }

    override fun equals(other: Any?): Boolean =
        other is Target && other.scheme == scheme && other.authority == authority && other.path == path

    override fun hashCode(): Int = listOf(scheme, authority, path).hashCode()

    override fun toString(): String = url()
}

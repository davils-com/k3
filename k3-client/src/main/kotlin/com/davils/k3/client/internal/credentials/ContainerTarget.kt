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

package com.davils.k3.client.internal.credentials

import com.davils.k3.core.endpoint.Endpoint
import com.davils.k3.core.endpoint.Scheme
import com.davils.knot.environment.Environment

private const val FULL_URI: String = "AWS_CONTAINER_CREDENTIALS_FULL_URI"
private const val RELATIVE_URI: String = "AWS_CONTAINER_CREDENTIALS_RELATIVE_URI"
private const val AUTHORIZATION: String = "AWS_CONTAINER_AUTHORIZATION_TOKEN"
private const val SCHEME_SEPARATOR: String = "://"
private const val SLASH: Char = '/'

internal data class ContainerTarget(val url: String, val endpoint: Endpoint) {
    companion object {
        fun of(environment: Environment): ContainerTarget? {
            val relative = valueOf(environment, RELATIVE_URI)?.takeIf { path -> path.startsWith(SLASH) }
            val url = relative?.let { path -> MetadataEndpoints.CONTAINER + path } ?: valueOf(environment, FULL_URI)
            val endpoint = url?.let(::endpointOf)?.takeIf(::isTrusted) ?: return null
            return ContainerTarget(url, endpoint)
        }

        fun authorizationOf(environment: Environment): String? = valueOf(environment, AUTHORIZATION)

        private fun endpointOf(url: String): Endpoint? {
            val authorityStart = url.indexOf(SCHEME_SEPARATOR) + SCHEME_SEPARATOR.length
            val authorityEnd = url.indexOf(SLASH, startIndex = authorityStart)
            val origin = url.takeIf { authorityEnd < 0 } ?: url.substring(startIndex = 0, endIndex = authorityEnd)
            return Endpoint.parseOrNull(origin)
        }

        private fun isTrusted(endpoint: Endpoint): Boolean =
            endpoint.scheme == Scheme.Https || endpoint.host in MetadataEndpoints.trustedContainerHosts

        private fun valueOf(environment: Environment, name: String): String? {
            val value = environment.variable(name)?.trim()
            return value?.takeIf(String::isNotEmpty)
        }
    }
}

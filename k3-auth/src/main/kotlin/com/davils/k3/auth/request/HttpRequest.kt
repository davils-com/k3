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

package com.davils.k3.auth.request

import com.davils.k3.core.encoding.UriEncoding
import com.davils.k3.core.endpoint.Target
import com.davils.kore.core.annotation.DavilsInternal
import com.davils.kore.core.collection.immutableList
import com.davils.kore.core.collection.immutableMap

/**
 * A request as signing sees it: method, target, query and headers, without the body. Header names are kept in lower
 * case.
 *
 * @property method the method.
 * @property target where the request goes.
 * @param query the parameters of the query, not yet encoded.
 * @param headers the headers, in any case.
 * @since 1.0.0
 */
public class HttpRequest(
    public val method: Method,
    public val target: Target,
    query: List<QueryParameter> = emptyList(),
    headers: Map<String, String> = emptyMap(),
) {
    /**
     * The parameters of the query, not yet encoded.
     *
     * @since 1.0.0
     */
    public val query: List<QueryParameter> = query.immutableList()

    /**
     * The headers, keyed in lower case.
     *
     * @since 1.0.0
     */
    public val headers: Map<String, String> = headers.mapKeys { (name, _) -> name.lowercase() }.immutableMap()

    private val identity: List<Any> get() = listOf(method, target, this.query, this.headers)

    init {
        require(this.headers.size == headers.size) { "A header is named twice in different case" }
    }

    /**
     * The URL of this request with its encoded query.
     *
     * @since 1.0.0
     */
    public val url: String get() = target.url(queryText())

    /**
     * This request with [added] headers, which replace headers of the same name.
     *
     * @param added the headers to add.
     * @return the new request.
     * @since 1.0.0
     */
    public fun withHeaders(added: Map<String, String>): HttpRequest =
        HttpRequest(method = method, target = target, query = query, headers = headers + lowered(added))

    /**
     * This request with [added] parameters at the end of its query.
     *
     * @param added the parameters to add.
     * @return the new request.
     * @since 1.0.0
     */
    public fun withQuery(added: List<QueryParameter>): HttpRequest =
        HttpRequest(method = method, target = target, query = query + added, headers = headers)

    override fun equals(other: Any?): Boolean = other is HttpRequest && identity == other.identity

    override fun hashCode(): Int = identity.hashCode()

    override fun toString(): String = "HttpRequest(${method.wireName} ${target.host}, ${headers.keys})"

    private fun queryText(): String = query.joinToString(separator = "&") { parameter ->
        "${UriEncoding.component(parameter.name)}=${UriEncoding.component(parameter.value)}"
    }

    private fun lowered(headers: Map<String, String>): Map<String, String> =
        headers.mapKeys { (name, _) -> name.lowercase() }
}

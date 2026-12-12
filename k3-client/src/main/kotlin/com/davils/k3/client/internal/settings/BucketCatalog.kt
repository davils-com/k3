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

package com.davils.k3.client.internal.settings

import com.davils.k3.auth.request.Method
import com.davils.k3.auth.request.QueryParameter
import com.davils.k3.client.internal.engine.Pages
import com.davils.k3.client.internal.execution.Request
import com.davils.k3.client.settings.SettingCatalog
import com.davils.k3.core.failure.Failure
import com.davils.kore.core.outcome.Outcome
import kotlinx.coroutines.flow.Flow

private const val MAX_ID: Int = 64
private const val INVALID_ID: String = "a configuration id has 1 to 64 visible characters"

internal class BucketCatalog<T, L>(
    private val resource: SettingResource,
    private val codec: DocumentCodec<T>,
    private val listing: CatalogListing<T, L>,
) : SettingCatalog<T> {
    private val pages = XmlDocument(listing.page)

    override suspend fun get(id: String): Outcome<T, Failure> =
        checked(id, "Get", Method.Get) { request -> resource.read(request, codec) }

    override suspend fun put(id: String, value: T): Outcome<Unit, Failure> =
        checked(id, "Put", Method.Put) { request -> resource.write(request, codec, value) }

    override suspend fun delete(id: String): Outcome<Unit, Failure> =
        checked(id, "Delete", Method.Delete) { request -> resource.remove(request) }

    override fun list(): Flow<Outcome<T, Failure>> = Pages.of<L, T, String>(
        fetch = { token -> resource.read(resource.request("List", Method.Get, tokenOf(token)), pages) },
        items = listing.items,
        next = { page -> listing.next(page)?.takeIf(String::isNotEmpty) },
    )

    override fun toString(): String = "BucketCatalog($resource, $codec)"

    private suspend fun <R> checked(
        id: String,
        verb: String,
        method: Method,
        send: suspend (Request) -> Outcome<R, Failure>,
    ): Outcome<R, Failure> {
        val isValid =
            id.length in 1..MAX_ID && id.none { character -> character.isWhitespace() || character.isISOControl() }
        if (!isValid) return Outcome.Failure(Failure.Refused(INVALID_ID))
        return send(resource.request(verb, method, listOf(QueryParameter(name = "id", value = id))))
    }

    private fun tokenOf(token: String?): List<QueryParameter> =
        listOfNotNull(token?.let { found -> QueryParameter(name = "continuation-token", value = found) })
}

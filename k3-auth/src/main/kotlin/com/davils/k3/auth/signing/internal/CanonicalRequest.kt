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

package com.davils.k3.auth.signing.internal

import com.davils.k3.auth.request.HttpRequest
import com.davils.k3.core.encoding.UriEncoding
import com.davils.kore.core.annotation.DavilsInternal

private const val LINE: String = "\n"
private const val SEPARATOR: String = ";"
private val whitespace: Regex = Regex("\\s+")
private val unsigned: Set<String> = setOf("authorization", "user-agent", "expect", "x-amzn-trace-id", "connection")

internal class CanonicalRequest(request: HttpRequest, payloadHash: String) {
    private val headers: List<Pair<String, String>> = headersOf(request)

    val signedHeaders: String = headers.joinToString(SEPARATOR) { (name, _) -> name }

    val text: String = listOf(
        request.method.wireName,
        request.target.path,
        queryOf(request),
        headers.joinToString(separator = "") { (name, value) -> "$name:$value$LINE" },
        signedHeaders,
        payloadHash,
    ).joinToString(LINE)

    private fun headersOf(request: HttpRequest): List<Pair<String, String>> {
        val signed = request.headers.filterKeys { name -> name !in unsigned }
        val normalized = signed.map { (name, value) -> name to value.trim().replace(whitespace, " ") }
        return normalized.sortedBy { (name, _) -> name }
    }

    private fun queryOf(request: HttpRequest): String {
        val encoded = request.query.map { parameter ->
            UriEncoding.component(parameter.name) to UriEncoding.component(parameter.value)
        }
        val sorted = encoded.sortedWith(compareBy({ (name, _) -> name }, { (_, value) -> value }))
        return sorted.joinToString(separator = "&") { (name, value) -> "$name=$value" }
    }
}

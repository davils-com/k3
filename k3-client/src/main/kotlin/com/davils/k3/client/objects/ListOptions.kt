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

package com.davils.k3.client.objects

import com.davils.k3.client.internal.Descriptions

/**
 * Which objects a listing names.
 *
 * @property prefix only keys that start with it, or `null` for all.
 * @property delimiter the character sequence that groups keys into common prefixes, such as `/`, or `null` for
 *   none.
 * @property startAfter only keys after it, or `null`.
 * @property pageSize how many entries S3 sends at most per page; 1 to 1000.
 * @throws IllegalArgumentException if [pageSize] lies outside 1 to 1000 or [delimiter] is empty.
 * @since 1.0.0
 */
public class ListOptions(
    public val prefix: String? = null,
    public val delimiter: String? = null,
    public val startAfter: String? = null,
    public val pageSize: Int = MAX_PAGE_SIZE,
) {
    private val identity: List<Any?> get() = listOf(prefix, delimiter, startAfter, pageSize)

    init {
        require(pageSize in 1..MAX_PAGE_SIZE) { "A page holds 1 to $MAX_PAGE_SIZE entries" }
        require(delimiter == null || delimiter.isNotEmpty()) { "A delimiter is not empty" }
    }

    override fun equals(other: Any?): Boolean = other is ListOptions && other.identity == identity

    override fun hashCode(): Int = identity.hashCode()

    override fun toString(): String = Descriptions.describe(
        "ListOptions",
        "delimiter" to delimiter,
        "pageSize" to pageSize,
    )

    private companion object {
        private const val MAX_PAGE_SIZE: Int = 1_000
    }
}

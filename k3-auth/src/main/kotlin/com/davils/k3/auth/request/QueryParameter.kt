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

import com.davils.kore.core.annotation.DavilsInternal
import com.davils.kore.core.text.SafeText

/**
 * A parameter of the query of a request, not yet encoded.
 *
 * @property name the name.
 * @property value the value, empty for a parameter without one such as `?uploads`.
 * @since 1.0.0
 */
public class QueryParameter(public val name: String, public val value: String = "") {
    private val identity: List<Any> get() = listOf(name, value)

    init {
        require(name.isNotEmpty()) { "A query parameter has a name" }
    }

    override fun equals(other: Any?): Boolean = other is QueryParameter && other.identity == identity

    override fun hashCode(): Int = identity.hashCode()

    override fun toString(): String = "QueryParameter(${SafeText.text(name)})"
}

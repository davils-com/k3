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

package com.davils.k3.core.contract.internal

import com.davils.kore.core.annotation.DavilsInternal
import com.davils.kore.core.text.SafeText

private const val NULL: String = "null"

internal object Descriptions {
    val REDACTED: Any = Redacted

    fun describe(name: String, parts: List<Pair<String, Any?>>): String =
        parts.joinToString(prefix = "$name(", postfix = ")") { (key, value) -> "$key=${render(value)}" }

    private fun render(value: Any?): String {
        val text = (value as? CharSequence)?.let(SafeText::text)
        val items = (value as? Collection<*>)?.joinToString(prefix = "[", postfix = "]", transform = ::render)
        val entries = (value as? Map<*, *>)?.let(::renderMap)
        return text ?: items ?: entries ?: value?.toString() ?: NULL
    }

    private fun renderMap(map: Map<*, *>): String =
        map.entries.joinToString(prefix = "{", postfix = "}", transform = ::renderEntry)

    private fun renderEntry(entry: Map.Entry<*, *>): String = "${render(entry.key)}=${render(entry.value)}"

    private object Redacted {
        override fun toString(): String = SafeText.REDACTED
    }
}

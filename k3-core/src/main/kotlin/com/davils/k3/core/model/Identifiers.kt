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

package com.davils.k3.core.model

import com.davils.k3.core.Limits

internal object Identifiers {
    fun isIdentifier(value: String): Boolean {
        val isSized = value.length in 1..Limits.MAX_IDENTIFIER_LENGTH
        return isSized && value.isNotBlank() && value.all(::isVisible)
    }

    private fun isVisible(character: Char): Boolean = !character.isISOControl()
}

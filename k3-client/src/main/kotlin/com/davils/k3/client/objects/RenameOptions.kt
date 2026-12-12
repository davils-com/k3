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
 * How an object of a directory bucket is renamed.
 *
 * @property conditions what must hold for the target key, such as that it does not exist.
 * @property sourceConditions what must hold for the source key.
 * @property clientToken a token of at most 64 characters that makes repeating the same rename harmless, or `null`.
 * @throws IllegalArgumentException if [clientToken] is blank or longer than 64 characters.
 * @since 1.0.0
 */
public class RenameOptions(
    public val conditions: Conditions = Conditions(),
    public val sourceConditions: Conditions = Conditions(),
    public val clientToken: String? = null,
) {
    private val identity: List<Any?> get() = listOf(conditions, sourceConditions, clientToken)

    init {
        require(clientToken?.let { token -> token.isNotBlank() && token.length <= MAX_TOKEN } != false) {
            "A client token has 1 to 64 characters"
        }
    }

    override fun equals(other: Any?): Boolean = other is RenameOptions && other.identity == identity

    override fun hashCode(): Int = identity.hashCode()

    override fun toString(): String = Descriptions.describe(
        "RenameOptions",
        "conditions" to conditions,
        "sourceConditions" to sourceConditions,
    )

    private companion object {
        private const val MAX_TOKEN: Int = 64
    }
}

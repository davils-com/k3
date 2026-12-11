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

package com.davils.k3.core.contract.select

import com.davils.k3.core.contract.internal.Descriptions
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * The `CSV` element of S3 for S3 Select.
 *
 * @property quoteFields the `QuoteFields` element, or `null` if absent.
 * @property quoteEscapeCharacter the `QuoteEscapeCharacter` element, or `null` if absent.
 * @property recordDelimiter the `RecordDelimiter` element, or `null` if absent.
 * @property fieldDelimiter the `FieldDelimiter` element, or `null` if absent.
 * @property quoteCharacter the `QuoteCharacter` element, or `null` if absent.
 * @since 1.0.0
 */
@Serializable
@SerialName("CSV")
public class CsvOutput(
    public val quoteFields: String? = null,
    public val quoteEscapeCharacter: String? = null,
    public val recordDelimiter: String? = null,
    public val fieldDelimiter: String? = null,
    public val quoteCharacter: String? = null,
) {
    private val identity: List<Any?>
        get() = listOf(
            quoteFields,
            quoteEscapeCharacter,
            recordDelimiter,
            fieldDelimiter,
            quoteCharacter,
        )

    override fun equals(other: Any?): Boolean = other is CsvOutput && other.identity == identity

    override fun hashCode(): Int = identity.hashCode()

    override fun toString(): String = Descriptions.describe(
        name = "CsvOutput",
        parts = listOf(
            "quoteFields" to quoteFields,
            "quoteEscapeCharacter" to quoteEscapeCharacter,
            "recordDelimiter" to recordDelimiter,
            "fieldDelimiter" to fieldDelimiter,
            "quoteCharacter" to quoteCharacter,
        ),
    )
}

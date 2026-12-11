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
 * @property fileHeaderInfo the `FileHeaderInfo` element, or `null` if absent.
 * @property comments the `Comments` element, or `null` if absent.
 * @property quoteEscapeCharacter the `QuoteEscapeCharacter` element, or `null` if absent.
 * @property recordDelimiter the `RecordDelimiter` element, or `null` if absent.
 * @property fieldDelimiter the `FieldDelimiter` element, or `null` if absent.
 * @property quoteCharacter the `QuoteCharacter` element, or `null` if absent.
 * @property isQuotedRecordDelimiterAllowed the `AllowQuotedRecordDelimiter` element, or `null` if absent.
 * @since 1.0.0
 */
@Serializable
@SerialName("CSV")
public class CsvInput(
    public val fileHeaderInfo: String? = null,
    public val comments: String? = null,
    public val quoteEscapeCharacter: String? = null,
    public val recordDelimiter: String? = null,
    public val fieldDelimiter: String? = null,
    public val quoteCharacter: String? = null,
    @SerialName("AllowQuotedRecordDelimiter")
    public val isQuotedRecordDelimiterAllowed: Boolean? = null,
) {
    private val identity: List<Any?>
        get() = listOf(
            fileHeaderInfo,
            comments,
            quoteEscapeCharacter,
            recordDelimiter,
            fieldDelimiter,
            quoteCharacter,
            isQuotedRecordDelimiterAllowed,
        )

    override fun equals(other: Any?): Boolean = other is CsvInput && other.identity == identity

    override fun hashCode(): Int = identity.hashCode()

    override fun toString(): String = Descriptions.describe(
        name = "CsvInput",
        parts = listOf(
            "fileHeaderInfo" to fileHeaderInfo,
            "comments" to comments,
            "quoteEscapeCharacter" to quoteEscapeCharacter,
            "recordDelimiter" to recordDelimiter,
            "fieldDelimiter" to fieldDelimiter,
            "quoteCharacter" to quoteCharacter,
            "isQuotedRecordDelimiterAllowed" to isQuotedRecordDelimiterAllowed,
        ),
    )
}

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

package com.davils.k3.core.model

import com.davils.k3.core.model.internal.ETagSerializer
import com.davils.kore.core.annotation.DavilsInternal
import com.davils.kore.core.text.SafeText
import kotlinx.serialization.Serializable

private const val QUOTE: String = "\""
private const val WEAK: String = "W/"
private const val PART_SEPARATOR: Char = '-'

/**
 * The entity tag of an object or a part as S3 sends it, with or without quotes.
 *
 * @property value the entity tag as it was read.
 * @since 1.0.0
 */
@JvmInline
@Serializable(with = ETagSerializer::class)
public value class ETag private constructor(public val value: String) {
    /**
     * The entity tag without the weak prefix and without quotes.
     *
     * @since 1.0.0
     */
    public val unquoted: String get() = value.removePrefix(WEAK).removeSurrounding(QUOTE)

    /**
     * The entity tag in quotes, as the conditional headers of HTTP carry it.
     *
     * @since 1.0.0
     */
    public val quoted: String get() = "$QUOTE$unquoted$QUOTE"

    /**
     * The number of parts of an object a multipart upload completed, or `null` for any other entity tag.
     *
     * @since 1.0.0
     */
    public val parts: Int?
        get() = unquoted.substringAfterLast(PART_SEPARATOR, missingDelimiterValue = "").toIntOrNull()

    override fun toString(): String = SafeText.text(value)

    /**
     * Reading of entity tags.
     *
     * @since 1.0.0
     */
    public companion object {
        /**
         * Reads [text] as an entity tag.
         *
         * @param text the entity tag.
         * @return the entity tag, or `null` if [text] is blank, holds a control character or is longer than
         *   [com.davils.k3.core.Limits.MAX_IDENTIFIER_LENGTH] characters.
         * @since 1.0.0
         */
        public fun parseOrNull(text: String): ETag? = ETag(text).takeIf { Identifiers.isIdentifier(text) }

        /**
         * Reads [text] as an entity tag, as [parseOrNull] does.
         *
         * @param text the entity tag.
         * @return the entity tag.
         * @throws IllegalArgumentException if [text] is no entity tag; the message never repeats it.
         * @since 1.0.0
         */
        public fun parse(text: String): ETag =
            requireNotNull(parseOrNull(text)) { "An entity tag is visible text that is not blank" }
    }
}

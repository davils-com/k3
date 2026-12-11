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

import com.davils.k3.core.model.internal.RetrievalTierSerializer
import com.davils.kore.core.annotation.DavilsInternal
import com.davils.kore.core.text.SafeText
import kotlinx.serialization.Serializable

/**
 * How fast S3 restores an archived object, and at which cost. The named values are those of AWS; a compatible
 * service may report others, which [parseOrNull] keeps as they are.
 *
 * @property value the value as S3 names it.
 * @since 1.0.0
 */
@JvmInline
@Serializable(with = RetrievalTierSerializer::class)
public value class RetrievalTier private constructor(public val value: String) {
    override fun toString(): String = SafeText.text(value)

    /**
     * The values S3 defines and reading of others.
     *
     * @since 1.0.0
     */
    public companion object {
        /**
         * `Standard`.
         *
         * @since 1.0.0
         */
        public val Standard: RetrievalTier = RetrievalTier("Standard")

        /**
         * `Bulk`.
         *
         * @since 1.0.0
         */
        public val Bulk: RetrievalTier = RetrievalTier("Bulk")

        /**
         * `Expedited`.
         *
         * @since 1.0.0
         */
        public val Expedited: RetrievalTier = RetrievalTier("Expedited")

        /**
         * Reads [text] as a retrieval tier.
         *
         * @param text the text to read; it may come from an attacker.
         * @return the value, or `null` if [text] is blank, holds a control character or is longer than
         *   [com.davils.k3.core.Limits.MAX_IDENTIFIER_LENGTH] characters.
         * @since 1.0.0
         */
        public fun parseOrNull(text: String): RetrievalTier? =
            RetrievalTier(text).takeIf { Identifiers.isIdentifier(text) }

        /**
         * Reads [text] as a retrieval tier, as [parseOrNull] does.
         *
         * @param text the text to read.
         * @return the value.
         * @throws IllegalArgumentException if [text] is not a retrieval tier; the message never repeats it.
         * @since 1.0.0
         */
        public fun parse(text: String): RetrievalTier =
            requireNotNull(parseOrNull(text)) { "A retrieval tier is visible text that is not blank" }
    }
}

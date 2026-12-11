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

import com.davils.k3.core.model.internal.VersionIdSerializer
import com.davils.kore.core.annotation.DavilsInternal
import com.davils.kore.core.text.SafeText
import kotlinx.serialization.Serializable

private const val NULL_VERSION: String = "null"

/**
 * The version of an object in a bucket with versioning, or [Null] for the version an object had before versioning
 * was turned on.
 *
 * @property value the version as S3 hands it out.
 * @since 1.0.0
 */
@JvmInline
@Serializable(with = VersionIdSerializer::class)
public value class VersionId private constructor(public val value: String) {
    /**
     * Whether this is the version of an object written before versioning was turned on.
     *
     * @since 1.0.0
     */
    public val isNull: Boolean get() = value == NULL_VERSION

    override fun toString(): String = SafeText.text(value)

    /**
     * Reading of versions.
     *
     * @since 1.0.0
     */
    public companion object {
        /**
         * The version `null` of an object written before versioning was turned on.
         *
         * @since 1.0.0
         */
        public val Null: VersionId = VersionId(NULL_VERSION)

        /**
         * Reads [text] as a version.
         *
         * @param text the version.
         * @return the version, or `null` if [text] is blank, holds a control character or is longer than
         *   [com.davils.k3.core.Limits.MAX_IDENTIFIER_LENGTH] characters.
         * @since 1.0.0
         */
        public fun parseOrNull(text: String): VersionId? = VersionId(text).takeIf { Identifiers.isIdentifier(text) }

        /**
         * Reads [text] as a version, as [parseOrNull] does.
         *
         * @param text the version.
         * @return the version.
         * @throws IllegalArgumentException if [text] is no version; the message never repeats it.
         * @since 1.0.0
         */
        public fun parse(text: String): VersionId =
            requireNotNull(parseOrNull(text)) { "A version is visible text that is not blank" }
    }
}

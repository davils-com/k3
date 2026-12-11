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

import com.davils.k3.core.model.internal.UploadIdSerializer
import com.davils.kore.core.annotation.DavilsInternal
import com.davils.kore.core.text.SafeText
import kotlinx.serialization.Serializable

/**
 * The id of a multipart upload as S3 hands it out.
 *
 * @property value the id.
 * @since 1.0.0
 */
@JvmInline
@Serializable(with = UploadIdSerializer::class)
public value class UploadId private constructor(public val value: String) {
    override fun toString(): String = SafeText.text(value)

    /**
     * Reading of upload ids.
     *
     * @since 1.0.0
     */
    public companion object {
        /**
         * Reads [text] as an upload id.
         *
         * @param text the id.
         * @return the upload id, or `null` if [text] is blank, holds a control character or is longer than
         *   [com.davils.k3.core.Limits.MAX_IDENTIFIER_LENGTH] characters.
         * @since 1.0.0
         */
        public fun parseOrNull(text: String): UploadId? = UploadId(text).takeIf { Identifiers.isIdentifier(text) }

        /**
         * Reads [text] as an upload id, as [parseOrNull] does.
         *
         * @param text the id.
         * @return the upload id.
         * @throws IllegalArgumentException if [text] is no upload id; the message never repeats it.
         * @since 1.0.0
         */
        public fun parse(text: String): UploadId =
            requireNotNull(parseOrNull(text)) { "An upload id is visible text that is not blank" }
    }
}

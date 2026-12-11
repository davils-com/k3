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

import com.davils.k3.core.model.internal.PermissionSerializer
import com.davils.kore.core.annotation.DavilsInternal
import com.davils.kore.core.text.SafeText
import kotlinx.serialization.Serializable

/**
 * A permission an access control list grants. The named values are those of AWS; a compatible service may report
 * others, which [parseOrNull] keeps as they are.
 *
 * @property value the value as S3 names it.
 * @since 1.0.0
 */
@JvmInline
@Serializable(with = PermissionSerializer::class)
public value class Permission private constructor(public val value: String) {
    override fun toString(): String = SafeText.text(value)

    /**
     * The values S3 defines and reading of others.
     *
     * @since 1.0.0
     */
    public companion object {
        /**
         * `FULL_CONTROL`.
         *
         * @since 1.0.0
         */
        public val FullControl: Permission = Permission("FULL_CONTROL")

        /**
         * `WRITE`.
         *
         * @since 1.0.0
         */
        public val Write: Permission = Permission("WRITE")

        /**
         * `WRITE_ACP`.
         *
         * @since 1.0.0
         */
        public val WriteAcp: Permission = Permission("WRITE_ACP")

        /**
         * `READ`.
         *
         * @since 1.0.0
         */
        public val Read: Permission = Permission("READ")

        /**
         * `READ_ACP`.
         *
         * @since 1.0.0
         */
        public val ReadAcp: Permission = Permission("READ_ACP")

        /**
         * Reads [text] as a permission.
         *
         * @param text the text to read; it may come from an attacker.
         * @return the value, or `null` if [text] is blank, holds a control character or is longer than
         *   [com.davils.k3.core.Limits.MAX_IDENTIFIER_LENGTH] characters.
         * @since 1.0.0
         */
        public fun parseOrNull(text: String): Permission? = Permission(text).takeIf { Identifiers.isIdentifier(text) }

        /**
         * Reads [text] as a permission, as [parseOrNull] does.
         *
         * @param text the text to read.
         * @return the value.
         * @throws IllegalArgumentException if [text] is not a permission; the message never repeats it.
         * @since 1.0.0
         */
        public fun parse(text: String): Permission =
            requireNotNull(parseOrNull(text)) { "A permission is visible text that is not blank" }
    }
}

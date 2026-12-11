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

import com.davils.k3.core.model.internal.EncryptionAlgorithmSerializer
import com.davils.kore.core.annotation.DavilsInternal
import com.davils.kore.core.text.SafeText
import kotlinx.serialization.Serializable

/**
 * The algorithm of server-side encryption S3 reports for an object or applies by default to a bucket. The named
 * values are those of AWS; a compatible service may report others, which [parseOrNull] keeps as they are.
 *
 * @property value the value as S3 names it.
 * @since 1.0.0
 */
@JvmInline
@Serializable(with = EncryptionAlgorithmSerializer::class)
public value class EncryptionAlgorithm private constructor(public val value: String) {
    override fun toString(): String = SafeText.text(value)

    /**
     * The values S3 defines and reading of others.
     *
     * @since 1.0.0
     */
    public companion object {
        /**
         * `AES256`.
         *
         * @since 1.0.0
         */
        public val Aes256: EncryptionAlgorithm = EncryptionAlgorithm("AES256")

        /**
         * `aws:kms`.
         *
         * @since 1.0.0
         */
        public val Kms: EncryptionAlgorithm = EncryptionAlgorithm("aws:kms")

        /**
         * `aws:kms:dsse`.
         *
         * @since 1.0.0
         */
        public val DualLayerKms: EncryptionAlgorithm = EncryptionAlgorithm("aws:kms:dsse")

        /**
         * Reads [text] as an encryption algorithm.
         *
         * @param text the text to read; it may come from an attacker.
         * @return the value, or `null` if [text] is blank, holds a control character or is longer than
         *   [com.davils.k3.core.Limits.MAX_IDENTIFIER_LENGTH] characters.
         * @since 1.0.0
         */
        public fun parseOrNull(text: String): EncryptionAlgorithm? =
            EncryptionAlgorithm(text).takeIf { Identifiers.isIdentifier(text) }

        /**
         * Reads [text] as an encryption algorithm, as [parseOrNull] does.
         *
         * @param text the text to read.
         * @return the value.
         * @throws IllegalArgumentException if [text] is not an encryption algorithm; the message never repeats it.
         * @since 1.0.0
         */
        public fun parse(text: String): EncryptionAlgorithm =
            requireNotNull(parseOrNull(text)) { "An encryption algorithm is visible text that is not blank" }
    }
}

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

import com.davils.k3.core.Limits
import com.davils.kore.core.annotation.DavilsInternal
import com.davils.kore.core.collection.immutableMap

private const val TAB: Char = '\t'
private const val TOKEN_SYMBOLS: String = "!#$%&'*+.^_`|~-"

/**
 * The user metadata of an object, sent as `x-amz-meta-*` headers: keys are tokens of HTTP kept in lower case, values
 * are visible text, and keys and values together hold at most [Limits.MAX_METADATA_BYTES] bytes in UTF-8. Its
 * `toString` shows only the keys.
 *
 * @property entries the entries, keyed in lower case.
 * @since 1.0.0
 */
@JvmInline
public value class Metadata private constructor(public val entries: Map<String, String>) {
    /**
     * The bytes S3 counts against its limit: every key and value in UTF-8.
     *
     * @since 1.0.0
     */
    public val bytes: Int
        get() = entries.entries.sumOf { (key, value) -> key.encodeToByteArray().size + value.encodeToByteArray().size }

    /**
     * The value of [key], ignoring case.
     *
     * @param key the key.
     * @return the value, or `null` if there is none.
     * @since 1.0.0
     */
    public operator fun get(key: String): String? = entries[key.lowercase()]

    override fun toString(): String = "Metadata(${entries.keys})"

    /**
     * Making of metadata.
     *
     * @since 1.0.0
     */
    public companion object {
        /**
         * No metadata.
         *
         * @since 1.0.0
         */
        public val None: Metadata = Metadata(emptyMap())

        /**
         * The metadata of [entries], with every key in lower case.
         *
         * @param entries the entries.
         * @return the metadata, or `null` if a key is no token of HTTP, two keys differ only in case, a value holds a
         *   control character other than a tab, or the entries are larger than [Limits.MAX_METADATA_BYTES] bytes.
         * @since 1.0.0
         */
        public fun ofOrNull(entries: Map<String, String>): Metadata? {
            val lowered = entries.mapKeys { (key, _) -> key.lowercase() }
            val isShaped = lowered.size == entries.size && entries.all(::isEntry)
            val metadata = Metadata(lowered.immutableMap())
            return metadata.takeIf { isShaped && metadata.bytes <= Limits.MAX_METADATA_BYTES }
        }

        /**
         * The metadata of [entries], as [ofOrNull] makes it.
         *
         * @param entries the entries.
         * @return the metadata.
         * @throws IllegalArgumentException if [entries] are no metadata; the message never repeats them.
         * @since 1.0.0
         */
        public fun of(entries: Map<String, String>): Metadata = requireNotNull(ofOrNull(entries)) {
            "Metadata are tokens and visible values of at most ${Limits.MAX_METADATA_BYTES} bytes"
        }

        private fun isToken(key: String): Boolean = key.isNotEmpty() && key.all(::isTokenCharacter)

        private fun isTokenCharacter(character: Char): Boolean {
            val isLetter = character in 'a'..'z' || character in 'A'..'Z'
            return isLetter || character in '0'..'9' || character in TOKEN_SYMBOLS
        }

        private fun isEntry(entry: Map.Entry<String, String>): Boolean =
            isToken(entry.key) && entry.value.all(::isValueCharacter)

        private fun isValueCharacter(character: Char): Boolean = character == TAB || !character.isISOControl()
    }
}

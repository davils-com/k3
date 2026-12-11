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
import com.davils.k3.core.model.internal.ObjectKeySerializer
import com.davils.kore.core.annotation.DavilsInternal
import com.davils.kore.core.text.SafeText
import kotlinx.serialization.Serializable

/**
 * The key of an object: one to [Limits.MAX_OBJECT_KEY_BYTES] bytes in UTF-8. Every character is allowed, as S3 allows
 * it; K3 percent-encodes the key wherever it is sent, so no key can escape its place in a request.
 *
 * @property value the key.
 * @since 1.0.0
 */
@JvmInline
@Serializable(with = ObjectKeySerializer::class)
public value class ObjectKey private constructor(public val value: String) : Comparable<ObjectKey> {
    /**
     * Compares the keys by their UTF-16 code units, which for every key without surrogates is the order of the UTF-8
     * bytes S3 lists them in.
     *
     * @param other the other key.
     * @return a negative number, zero or a positive number as this key sorts before, with or after [other].
     * @since 1.0.0
     */
    override fun compareTo(other: ObjectKey): Int = value.compareTo(other.value)

    override fun toString(): String = SafeText.text(value)

    /**
     * Reading of object keys.
     *
     * @since 1.0.0
     */
    public companion object {
        /**
         * Reads [text] as an object key.
         *
         * @param text the key.
         * @return the object key, or `null` if [text] is empty, longer than [Limits.MAX_OBJECT_KEY_BYTES] bytes in
         *   UTF-8 or holds an unpaired surrogate.
         * @since 1.0.0
         */
        public fun parseOrNull(text: String): ObjectKey? = ObjectKey(text).takeIf { isValid(text) }

        /**
         * Reads [text] as an object key, as [parseOrNull] does.
         *
         * @param text the key.
         * @return the object key.
         * @throws IllegalArgumentException if [text] is no object key; the message never repeats it.
         * @since 1.0.0
         */
        public fun parse(text: String): ObjectKey = requireNotNull(parseOrNull(text)) {
            "An object key has 1 to ${Limits.MAX_OBJECT_KEY_BYTES} bytes in UTF-8"
        }

        private fun isValid(text: String): Boolean {
            if (text.isEmpty() || text.length > Limits.MAX_OBJECT_KEY_BYTES) return false
            val bytes = runCatching { text.encodeToByteArray(throwOnInvalidSequence = true) }.getOrNull()
            return bytes != null && bytes.size <= Limits.MAX_OBJECT_KEY_BYTES
        }
    }
}

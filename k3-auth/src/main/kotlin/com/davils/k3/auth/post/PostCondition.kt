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

package com.davils.k3.auth.post

import com.davils.kore.core.annotation.DavilsInternal
import com.davils.kore.core.text.SafeText

/**
 * A condition of a browser POST policy that S3 checks against the fields of the form.
 *
 * @since 1.0.0
 */
public sealed interface PostCondition {
    /**
     * The field [field] must be [value].
     *
     * @property field the name of the field.
     * @property value the value it must have.
     * @since 1.0.0
     */
    public class Exactly(public val field: String, public val value: String) : PostCondition {
        private val identity: List<Any> get() = listOf(this.field, value)

        override fun equals(other: Any?): Boolean = other is Exactly && other.identity == identity

        override fun hashCode(): Int = identity.hashCode()

        override fun toString(): String = "Exactly(${SafeText.text(field)})"
    }

    /**
     * The field [field] must start with [prefix].
     *
     * @property field the name of the field.
     * @property prefix the prefix it must start with; empty for any value.
     * @since 1.0.0
     */
    public class StartsWith(public val field: String, public val prefix: String) : PostCondition {
        private val identity: List<Any> get() = listOf(this.field, prefix)

        override fun equals(other: Any?): Boolean = other is StartsWith && other.identity == identity

        override fun hashCode(): Int = identity.hashCode()

        override fun toString(): String = "StartsWith(${SafeText.text(field)})"
    }

    /**
     * The uploaded file must be from [minimum] to [maximum] bytes long.
     *
     * @property minimum the fewest bytes.
     * @property maximum the most bytes.
     * @throws IllegalArgumentException if [minimum] is negative or larger than [maximum].
     * @since 1.0.0
     */
    public class ContentLength(public val minimum: Long, public val maximum: Long) : PostCondition {
        init {
            require(minimum in 0..maximum) { "A content length range runs from 0 up to its maximum" }
        }

        private val identity: List<Any> get() = listOf(minimum, maximum)

        override fun equals(other: Any?): Boolean = other is ContentLength && other.identity == identity

        override fun hashCode(): Int = identity.hashCode()

        override fun toString(): String = "ContentLength($minimum..$maximum)"
    }
}

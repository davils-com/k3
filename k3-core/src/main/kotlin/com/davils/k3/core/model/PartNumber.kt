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

package com.davils.k3.core.model

import com.davils.k3.core.Limits
import com.davils.k3.core.model.internal.PartNumberSerializer
import kotlinx.serialization.Serializable

/**
 * The number of a part of a multipart upload, from [Limits.FIRST_PART_NUMBER] to [Limits.LAST_PART_NUMBER].
 *
 * @property value the number.
 * @since 1.0.0
 */
@JvmInline
@Serializable(with = PartNumberSerializer::class)
public value class PartNumber private constructor(public val value: Int) : Comparable<PartNumber> {
    /**
     * Compares the numbers.
     *
     * @param other the other part number.
     * @return a negative number, zero or a positive number as this number is lower than, equal to or higher than
     *   [other].
     * @since 1.0.0
     */
    override fun compareTo(other: PartNumber): Int = value.compareTo(other.value)

    override fun toString(): String = value.toString()

    /**
     * Making of part numbers.
     *
     * @since 1.0.0
     */
    public companion object {
        /**
         * The first part number.
         *
         * @since 1.0.0
         */
        public val First: PartNumber = PartNumber(Limits.FIRST_PART_NUMBER)

        /**
         * The last part number.
         *
         * @since 1.0.0
         */
        public val Last: PartNumber = PartNumber(Limits.LAST_PART_NUMBER)

        /**
         * The part number [value].
         *
         * @param value the number.
         * @return the part number, or `null` if [value] lies outside [Limits.FIRST_PART_NUMBER] to
         *   [Limits.LAST_PART_NUMBER].
         * @since 1.0.0
         */
        public fun ofOrNull(value: Int): PartNumber? =
            PartNumber(value).takeIf { value in Limits.FIRST_PART_NUMBER..Limits.LAST_PART_NUMBER }

        /**
         * The part number [value], as [ofOrNull] makes it.
         *
         * @param value the number.
         * @return the part number.
         * @throws IllegalArgumentException if [value] is no part number.
         * @since 1.0.0
         */
        public fun of(value: Int): PartNumber = requireNotNull(ofOrNull(value)) {
            "A part number lies between ${Limits.FIRST_PART_NUMBER} and ${Limits.LAST_PART_NUMBER}, but was $value"
        }
    }
}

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

import com.davils.k3.core.model.internal.RegionSerializer
import kotlinx.serialization.Serializable

private const val MAX_LENGTH: Int = 64
private val pattern: Regex = Regex("[a-z0-9]+(-[a-z0-9]+)*")

/**
 * A region of AWS or of a compatible service: lower case letters and digits joined by hyphens, such as `eu-central-1`.
 *
 * @property value the region.
 * @since 1.0.0
 */
@JvmInline
@Serializable(with = RegionSerializer::class)
public value class Region private constructor(public val value: String) {
    override fun toString(): String = value

    /**
     * Reading of regions and the regions K3 names itself.
     *
     * @since 1.0.0
     */
    public companion object {
        /**
         * `us-east-1`, the region of a bucket whose location S3 reports as empty.
         *
         * @since 1.0.0
         */
        public val UsEast1: Region = Region("us-east-1")

        /**
         * `eu-west-1`, the region of a bucket whose location S3 reports as `EU`.
         *
         * @since 1.0.0
         */
        public val EuWest1: Region = Region("eu-west-1")

        /**
         * `eu-central-1`.
         *
         * @since 1.0.0
         */
        public val EuCentral1: Region = Region("eu-central-1")

        /**
         * Reads [text] as a region.
         *
         * @param text the region.
         * @return the region, or `null` if [text] is not lower case letters and digits joined by single hyphens or is
         *   longer than 64 characters.
         * @since 1.0.0
         */
        public fun parseOrNull(text: String): Region? {
            val isValid = text.length <= MAX_LENGTH && pattern.matches(text)
            return Region(text).takeIf { isValid }
        }

        /**
         * Reads [text] as a region, as [parseOrNull] does.
         *
         * @param text the region.
         * @return the region.
         * @throws IllegalArgumentException if [text] is no region; the message never repeats it.
         * @since 1.0.0
         */
        public fun parse(text: String): Region =
            requireNotNull(parseOrNull(text)) { "A region is lower case letters and digits joined by hyphens" }
    }
}

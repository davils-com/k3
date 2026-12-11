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

package com.davils.k3.core.checksum

/**
 * What the checksum of an object made from parts covers.
 *
 * @property wireName the name S3 gives the type.
 * @since 1.0.0
 */
public enum class ChecksumType(public val wireName: String) {
    /**
     * The checksum of the whole object, which the CRC algorithms can combine from the checksums of the parts.
     *
     * @since 1.0.0
     */
    FullObject(wireName = "FULL_OBJECT"),

    /**
     * The checksum of the checksums of the parts, written with the number of parts, such as `AAAAAA==-3`.
     *
     * @since 1.0.0
     */
    Composite(wireName = "COMPOSITE"),
    ;

    /**
     * Reading of checksum types.
     *
     * @since 1.0.0
     */
    public companion object {
        /**
         * The type S3 names [name], ignoring case.
         *
         * @param name the name, such as `COMPOSITE`.
         * @return the type, or `null` if S3 knows none of that name.
         * @since 1.0.0
         */
        public fun ofWireNameOrNull(name: String): ChecksumType? =
            entries.firstOrNull { type -> type.wireName.equals(name, ignoreCase = true) }
    }
}

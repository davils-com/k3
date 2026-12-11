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

import com.davils.k3.core.model.internal.StorageClassSerializer
import com.davils.kore.core.annotation.DavilsInternal
import com.davils.kore.core.text.SafeText
import kotlinx.serialization.Serializable

/**
 * The storage class of an object. The named values are those of AWS; a compatible service may report others, which
 * [parseOrNull] keeps as they are.
 *
 * @property value the storage class as S3 names it.
 * @since 1.0.0
 */
@JvmInline
@Serializable(with = StorageClassSerializer::class)
public value class StorageClass private constructor(public val value: String) {
    override fun toString(): String = SafeText.text(value)

    /**
     * The storage classes of AWS and reading of others.
     *
     * @since 1.0.0
     */
    public companion object {
        /**
         * `STANDARD`.
         *
         * @since 1.0.0
         */
        public val Standard: StorageClass = StorageClass("STANDARD")

        /**
         * `REDUCED_REDUNDANCY`.
         *
         * @since 1.0.0
         */
        public val ReducedRedundancy: StorageClass = StorageClass("REDUCED_REDUNDANCY")

        /**
         * `STANDARD_IA`.
         *
         * @since 1.0.0
         */
        public val StandardInfrequentAccess: StorageClass = StorageClass("STANDARD_IA")

        /**
         * `ONEZONE_IA`.
         *
         * @since 1.0.0
         */
        public val OneZoneInfrequentAccess: StorageClass = StorageClass("ONEZONE_IA")

        /**
         * `INTELLIGENT_TIERING`.
         *
         * @since 1.0.0
         */
        public val IntelligentTiering: StorageClass = StorageClass("INTELLIGENT_TIERING")

        /**
         * `GLACIER`.
         *
         * @since 1.0.0
         */
        public val Glacier: StorageClass = StorageClass("GLACIER")

        /**
         * `GLACIER_IR`.
         *
         * @since 1.0.0
         */
        public val GlacierInstantRetrieval: StorageClass = StorageClass("GLACIER_IR")

        /**
         * `DEEP_ARCHIVE`.
         *
         * @since 1.0.0
         */
        public val DeepArchive: StorageClass = StorageClass("DEEP_ARCHIVE")

        /**
         * `OUTPOSTS`.
         *
         * @since 1.0.0
         */
        public val Outposts: StorageClass = StorageClass("OUTPOSTS")

        /**
         * `EXPRESS_ONEZONE`, the storage class of directory buckets.
         *
         * @since 1.0.0
         */
        public val ExpressOneZone: StorageClass = StorageClass("EXPRESS_ONEZONE")

        /**
         * Reads [text] as a storage class.
         *
         * @param text the storage class.
         * @return the storage class, or `null` if [text] is blank, holds a control character or is longer than
         *   [com.davils.k3.core.Limits.MAX_IDENTIFIER_LENGTH] characters.
         * @since 1.0.0
         */
        public fun parseOrNull(text: String): StorageClass? =
            StorageClass(text).takeIf { Identifiers.isIdentifier(text) }
    }
}

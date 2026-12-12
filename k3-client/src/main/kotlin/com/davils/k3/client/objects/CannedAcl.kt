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

package com.davils.k3.client.objects

import com.davils.kore.core.annotation.DavilsInternal
import com.davils.kore.core.text.SafeText

/**
 * A canned access control list of S3, such as `private` or `bucket-owner-full-control`. The named values are those
 * of AWS; [parseOrNull] reads others a compatible service may know.
 *
 * @property value the name S3 knows the list by.
 * @since 1.0.0
 */
@JvmInline
public value class CannedAcl private constructor(public val value: String) {
    override fun toString(): String = SafeText.text(value)

    /**
     * The canned lists S3 defines and reading of others.
     *
     * @since 1.0.0
     */
    public companion object {
        private val token: Regex = Regex("[a-z][a-z-]{0,63}")

        /**
         * `private`: only the owner has access.
         *
         * @since 1.0.0
         */
        public val Private: CannedAcl = CannedAcl("private")

        /**
         * `public-read`: everyone may read.
         *
         * @since 1.0.0
         */
        public val PublicRead: CannedAcl = CannedAcl("public-read")

        /**
         * `public-read-write`: everyone may read and write.
         *
         * @since 1.0.0
         */
        public val PublicReadWrite: CannedAcl = CannedAcl("public-read-write")

        /**
         * `authenticated-read`: every authenticated AWS user may read.
         *
         * @since 1.0.0
         */
        public val AuthenticatedRead: CannedAcl = CannedAcl("authenticated-read")

        /**
         * `aws-exec-read`: Amazon EC2 may read to bundle images.
         *
         * @since 1.0.0
         */
        public val AwsExecRead: CannedAcl = CannedAcl("aws-exec-read")

        /**
         * `bucket-owner-read`: the owner of the bucket may read.
         *
         * @since 1.0.0
         */
        public val BucketOwnerRead: CannedAcl = CannedAcl("bucket-owner-read")

        /**
         * `bucket-owner-full-control`: the owner of the bucket has full control.
         *
         * @since 1.0.0
         */
        public val BucketOwnerFullControl: CannedAcl = CannedAcl("bucket-owner-full-control")

        /**
         * Reads [text] as a canned access control list.
         *
         * @param text the name, lower case letters and hyphens of at most 64 characters.
         * @return the list, or `null` if [text] is no such name.
         * @since 1.0.0
         */
        public fun parseOrNull(text: String): CannedAcl? = CannedAcl(text).takeIf { token.matches(text) }
    }
}

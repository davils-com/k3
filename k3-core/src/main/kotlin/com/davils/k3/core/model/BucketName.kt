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
import com.davils.k3.core.model.internal.BucketNameSerializer
import kotlinx.serialization.Serializable

private const val DNS_MINIMUM: Int = 3
private const val DNS_MAXIMUM: Int = 63
private const val DIRECTORY_SUFFIX: String = "--x-s3"
private const val ZONE_SEPARATOR: String = "--"
private const val SLASH: Char = '/'
private const val DOT: Char = '.'
private val dnsPattern: Regex = Regex("[a-z0-9][a-z0-9.-]*[a-z0-9]")
private val addressPattern: Regex = Regex("""\d{1,3}(\.\d{1,3}){3}""")

/**
 * The name of a bucket: one to [Limits.MAX_BUCKET_NAME_LENGTH] characters without a slash, whitespace or control
 * character. Names that follow the stricter DNS rules of AWS can be addressed as a virtual host.
 *
 * @property value the name.
 * @since 1.0.0
 */
@JvmInline
@Serializable(with = BucketNameSerializer::class)
public value class BucketName private constructor(public val value: String) {
    /**
     * Whether the name follows the DNS rules of AWS: 3 to 63 lower case letters, digits, dots and hyphens that start
     * and end with a letter or digit, without two dots in a row, and not shaped like an IPv4 address.
     *
     * @since 1.0.0
     */
    public val isDnsCompatible: Boolean get() = isDns(value)

    /**
     * Whether the name can be the first label of a host name: DNS compatible and without a dot, so that the
     * certificate of the endpoint still matches.
     *
     * @since 1.0.0
     */
    public val isVirtualHostable: Boolean get() = isDns(value) && DOT !in value

    /**
     * Whether the name is that of a directory bucket of S3 Express One Zone, which ends with `--x-s3`.
     *
     * @since 1.0.0
     */
    public val isDirectory: Boolean get() = value.endsWith(DIRECTORY_SUFFIX)

    /**
     * The availability zone of a directory bucket, such as `usw2-az1`, or `null` for any other bucket.
     *
     * @since 1.0.0
     */
    public val zone: String?
        get() {
            val name = value.removeSuffix(DIRECTORY_SUFFIX)
            val zone = name.substringAfterLast(ZONE_SEPARATOR, missingDelimiterValue = "")
            return zone.takeIf { isDirectory && it.isNotEmpty() }
        }

    override fun toString(): String = value

    /**
     * Reading of bucket names.
     *
     * @since 1.0.0
     */
    public companion object {
        /**
         * Reads [text] as a bucket name.
         *
         * @param text the name.
         * @return the bucket name, or `null` if [text] is empty, longer than [Limits.MAX_BUCKET_NAME_LENGTH]
         *   characters or holds a slash, whitespace or a control character.
         * @since 1.0.0
         */
        public fun parseOrNull(text: String): BucketName? = BucketName(text).takeIf { isValid(text) }

        /**
         * Reads [text] as a bucket name, as [parseOrNull] does.
         *
         * @param text the name.
         * @return the bucket name.
         * @throws IllegalArgumentException if [text] is no bucket name; the message never repeats it.
         * @since 1.0.0
         */
        public fun parse(text: String): BucketName = requireNotNull(parseOrNull(text)) {
            "A bucket name has 1 to ${Limits.MAX_BUCKET_NAME_LENGTH} characters without a slash or whitespace"
        }

        private fun isValid(text: String): Boolean {
            val isSized = text.length in 1..Limits.MAX_BUCKET_NAME_LENGTH
            return isSized &&
                text.none { character -> character == SLASH || character.isWhitespace() || character.isISOControl() }
        }

        private fun isDns(text: String): Boolean {
            val isSized = text.length in DNS_MINIMUM..DNS_MAXIMUM
            val isShaped = dnsPattern.matches(text) && ".." !in text
            return isSized && isShaped && !addressPattern.matches(text)
        }
    }
}

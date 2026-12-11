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

package com.davils.k3.core.contract.analytics

import com.davils.k3.core.contract.internal.Descriptions
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * The `S3BucketDestination` element of S3 for the storage class analysis of a bucket.
 *
 * @property format the `Format` element.
 * @property bucketAccountId the `BucketAccountId` element, or `null` if absent.
 * @property bucket the `Bucket` element.
 * @property prefix the `Prefix` element, or `null` if absent.
 * @since 1.0.0
 */
@Serializable
@SerialName("S3BucketDestination")
public class AnalyticsBucketDestination(
    public val format: String,
    public val bucketAccountId: String? = null,
    public val bucket: String,
    public val prefix: String? = null,
) {
    private val identity: List<Any?> get() = listOf(format, bucketAccountId, bucket, prefix)

    override fun equals(other: Any?): Boolean = other is AnalyticsBucketDestination && other.identity == identity

    override fun hashCode(): Int = identity.hashCode()

    override fun toString(): String = Descriptions.describe(
        name = "AnalyticsBucketDestination",
        parts = listOf(
            "format" to format,
            "bucketAccountId" to bucketAccountId,
            "bucket" to bucket,
            "prefix" to prefix,
        ),
    )
}

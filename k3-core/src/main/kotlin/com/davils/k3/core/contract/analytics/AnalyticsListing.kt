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
 * The `ListBucketAnalyticsConfigurationResult` element of S3 for the storage class analysis of a bucket.
 *
 * @property configurations the `AnalyticsConfiguration` elements.
 * @property isTruncated the `IsTruncated` element, or `null` if absent.
 * @property continuationToken the `ContinuationToken` element, or `null` if absent.
 * @property nextContinuationToken the `NextContinuationToken` element, or `null` if absent.
 * @since 1.0.0
 */
@Serializable
@SerialName("ListBucketAnalyticsConfigurationResult")
public class AnalyticsListing(
    @SerialName("AnalyticsConfiguration")
    public val configurations: List<AnalyticsConfiguration> = emptyList(),
    public val isTruncated: Boolean? = null,
    public val continuationToken: String? = null,
    public val nextContinuationToken: String? = null,
) {
    private val identity: List<Any?>
        get() = listOf(
            configurations,
            isTruncated,
            continuationToken,
            nextContinuationToken,
        )

    override fun equals(other: Any?): Boolean = other is AnalyticsListing && other.identity == identity

    override fun hashCode(): Int = identity.hashCode()

    override fun toString(): String = Descriptions.describe(
        name = "AnalyticsListing",
        parts = listOf(
            "configurations" to configurations,
            "isTruncated" to isTruncated,
            "continuationToken" to continuationToken,
            "nextContinuationToken" to nextContinuationToken,
        ),
    )
}

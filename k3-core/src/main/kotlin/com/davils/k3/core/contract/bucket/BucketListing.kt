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

package com.davils.k3.core.contract.bucket

import com.davils.k3.core.contract.common.Owner
import com.davils.k3.core.contract.internal.Descriptions
import com.davils.kxml.serialization.annotation.XmlWrapped
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * The `ListAllMyBucketsResult` element of S3 for the buckets of an account.
 *
 * @property owner the `Owner` element, or `null` if absent.
 * @property buckets the `Bucket` elements inside the `Buckets` element.
 * @property continuationToken the `ContinuationToken` element, or `null` if absent.
 * @property prefix the `Prefix` element, or `null` if absent.
 * @since 1.0.0
 */
@Serializable
@SerialName("ListAllMyBucketsResult")
public class BucketListing(
    public val owner: Owner? = null,
    @XmlWrapped("Bucket")
    public val buckets: List<BucketSummary> = emptyList(),
    public val continuationToken: String? = null,
    public val prefix: String? = null,
) {
    private val identity: List<Any?> get() = listOf(owner, buckets, continuationToken, prefix)

    override fun equals(other: Any?): Boolean = other is BucketListing && other.identity == identity

    override fun hashCode(): Int = identity.hashCode()

    override fun toString(): String = Descriptions.describe(
        name = "BucketListing",
        parts = listOf(
            "owner" to owner,
            "buckets" to buckets,
            "continuationToken" to continuationToken,
            "prefix" to prefix,
        ),
    )
}

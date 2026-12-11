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

import com.davils.k3.core.contract.internal.Descriptions
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * The `CreateBucketConfiguration` element of S3 for the buckets of an account.
 *
 * @property locationConstraint the `LocationConstraint` element, or `null` if absent.
 * @property location the `Location` element, or `null` if absent.
 * @property bucket the `Bucket` element, or `null` if absent.
 * @since 1.0.0
 */
@Serializable
@SerialName("CreateBucketConfiguration")
public class CreateBucketConfiguration(
    public val locationConstraint: String? = null,
    public val location: BucketLocationInfo? = null,
    public val bucket: BucketInfo? = null,
) {
    private val identity: List<Any?> get() = listOf(locationConstraint, location, bucket)

    override fun equals(other: Any?): Boolean = other is CreateBucketConfiguration && other.identity == identity

    override fun hashCode(): Int = identity.hashCode()

    override fun toString(): String = Descriptions.describe(
        name = "CreateBucketConfiguration",
        parts = listOf(
            "locationConstraint" to locationConstraint,
            "location" to location,
            "bucket" to bucket,
        ),
    )
}

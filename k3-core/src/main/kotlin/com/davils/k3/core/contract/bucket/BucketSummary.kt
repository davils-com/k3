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
import com.davils.k3.core.contract.internal.InstantSerializer
import com.davils.k3.core.model.BucketName
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlin.time.Instant

/**
 * The `Bucket` element of S3 for the buckets of an account.
 *
 * @property name the `Name` element.
 * @property creationDate the `CreationDate` element.
 * @property bucketRegion the `BucketRegion` element, or `null` if absent.
 * @since 1.0.0
 */
@Serializable
@SerialName("Bucket")
public class BucketSummary(
    public val name: BucketName,
    @Serializable(with = InstantSerializer::class)
    public val creationDate: Instant,
    public val bucketRegion: String? = null,
) {
    private val identity: List<Any?> get() = listOf(name, creationDate, bucketRegion)

    override fun equals(other: Any?): Boolean = other is BucketSummary && other.identity == identity

    override fun hashCode(): Int = identity.hashCode()

    override fun toString(): String = Descriptions.describe(
        name = "BucketSummary",
        parts = listOf(
            "name" to name,
            "creationDate" to creationDate,
            "bucketRegion" to bucketRegion,
        ),
    )
}

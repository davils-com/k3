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

package com.davils.k3.core.contract.lifecycle

import com.davils.k3.core.contract.internal.Descriptions
import com.davils.k3.core.contract.internal.InstantSerializer
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlin.time.Instant

/**
 * The `Expiration` element of S3 for the lifecycle configuration of a bucket.
 *
 * @property date the `Date` element, or `null` if absent.
 * @property days the `Days` element, or `null` if absent.
 * @property isExpiredObjectDeleteMarkerRemoved the `ExpiredObjectDeleteMarker` element, or `null` if absent.
 * @since 1.0.0
 */
@Serializable
@SerialName("Expiration")
public class Expiration(
    @Serializable(with = InstantSerializer::class)
    public val date: Instant? = null,
    public val days: Int? = null,
    @SerialName("ExpiredObjectDeleteMarker")
    public val isExpiredObjectDeleteMarkerRemoved: Boolean? = null,
) {
    private val identity: List<Any?> get() = listOf(date, days, isExpiredObjectDeleteMarkerRemoved)

    override fun equals(other: Any?): Boolean = other is Expiration && other.identity == identity

    override fun hashCode(): Int = identity.hashCode()

    override fun toString(): String = Descriptions.describe(
        name = "Expiration",
        parts = listOf(
            "date" to date,
            "days" to days,
            "isExpiredObjectDeleteMarkerRemoved" to isExpiredObjectDeleteMarkerRemoved,
        ),
    )
}

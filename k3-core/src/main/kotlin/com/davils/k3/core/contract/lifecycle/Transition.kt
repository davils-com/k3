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
import com.davils.k3.core.model.StorageClass
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlin.time.Instant

/**
 * The `Transition` element of S3 for the lifecycle configuration of a bucket.
 *
 * @property date the `Date` element, or `null` if absent.
 * @property days the `Days` element, or `null` if absent.
 * @property storageClass the `StorageClass` element.
 * @since 1.0.0
 */
@Serializable
@SerialName("Transition")
public class Transition(
    @Serializable(with = InstantSerializer::class)
    public val date: Instant? = null,
    public val days: Int? = null,
    public val storageClass: StorageClass,
) {
    private val identity: List<Any?> get() = listOf(date, days, storageClass)

    override fun equals(other: Any?): Boolean = other is Transition && other.identity == identity

    override fun hashCode(): Int = identity.hashCode()

    override fun toString(): String = Descriptions.describe(
        name = "Transition",
        parts = listOf(
            "date" to date,
            "days" to days,
            "storageClass" to storageClass,
        ),
    )
}

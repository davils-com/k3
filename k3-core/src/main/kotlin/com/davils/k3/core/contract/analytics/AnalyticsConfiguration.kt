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

import com.davils.k3.core.contract.common.RuleFilter
import com.davils.k3.core.contract.internal.Descriptions
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * The `AnalyticsConfiguration` element of S3 for the storage class analysis of a bucket.
 *
 * @property id the `Id` element.
 * @property filter the `Filter` element, or `null` if absent.
 * @property storageClassAnalysis the `StorageClassAnalysis` element.
 * @since 1.0.0
 */
@Serializable
@SerialName("AnalyticsConfiguration")
public class AnalyticsConfiguration(
    @SerialName("Id")
    public val id: String,
    public val filter: RuleFilter? = null,
    public val storageClassAnalysis: StorageClassAnalysis,
) {
    private val identity: List<Any?> get() = listOf(id, filter, storageClassAnalysis)

    override fun equals(other: Any?): Boolean = other is AnalyticsConfiguration && other.identity == identity

    override fun hashCode(): Int = identity.hashCode()

    override fun toString(): String = Descriptions.describe(
        name = "AnalyticsConfiguration",
        parts = listOf(
            "id" to id,
            "filter" to filter,
            "storageClassAnalysis" to storageClassAnalysis,
        ),
    )
}

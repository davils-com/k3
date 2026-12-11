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

package com.davils.k3.core.contract.tiering

import com.davils.k3.core.contract.common.RuleFilter
import com.davils.k3.core.contract.internal.Descriptions
import com.davils.k3.core.model.RuleStatus
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * The `IntelligentTieringConfiguration` element of S3 for the Intelligent-Tiering configuration of a bucket.
 *
 * @property id the `Id` element.
 * @property filter the `Filter` element, or `null` if absent.
 * @property status the `Status` element.
 * @property tierings the `Tiering` elements.
 * @since 1.0.0
 */
@Serializable
@SerialName("IntelligentTieringConfiguration")
public class TieringConfiguration(
    @SerialName("Id")
    public val id: String,
    public val filter: RuleFilter? = null,
    public val status: RuleStatus,
    @SerialName("Tiering")
    public val tierings: List<Tiering> = emptyList(),
) {
    private val identity: List<Any?> get() = listOf(id, filter, status, tierings)

    override fun equals(other: Any?): Boolean = other is TieringConfiguration && other.identity == identity

    override fun hashCode(): Int = identity.hashCode()

    override fun toString(): String = Descriptions.describe(
        name = "TieringConfiguration",
        parts = listOf(
            "id" to id,
            "filter" to filter,
            "status" to status,
            "tierings" to tierings,
        ),
    )
}

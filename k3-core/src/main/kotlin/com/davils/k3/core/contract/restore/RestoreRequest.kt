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

package com.davils.k3.core.contract.restore

import com.davils.k3.core.contract.internal.Descriptions
import com.davils.k3.core.model.RetrievalTier
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * The `RestoreRequest` element of S3 for the restoring of archived objects.
 *
 * @property days the `Days` element, or `null` if absent.
 * @property glacierJobParameters the `GlacierJobParameters` element, or `null` if absent.
 * @property type the `Type` element, or `null` if absent.
 * @property tier the `Tier` element, or `null` if absent.
 * @property description the `Description` element, or `null` if absent.
 * @since 1.0.0
 */
@Serializable
@SerialName("RestoreRequest")
public class RestoreRequest(
    public val days: Int? = null,
    public val glacierJobParameters: GlacierJobParameters? = null,
    public val type: String? = null,
    public val tier: RetrievalTier? = null,
    public val description: String? = null,
) {
    private val identity: List<Any?> get() = listOf(days, glacierJobParameters, type, tier, description)

    override fun equals(other: Any?): Boolean = other is RestoreRequest && other.identity == identity

    override fun hashCode(): Int = identity.hashCode()

    override fun toString(): String = Descriptions.describe(
        name = "RestoreRequest",
        parts = listOf(
            "days" to days,
            "glacierJobParameters" to glacierJobParameters,
            "type" to type,
            "tier" to tier,
            "description" to description,
        ),
    )
}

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

package com.davils.k3.core.contract.inventory

import com.davils.k3.core.contract.internal.Descriptions
import com.davils.kxml.serialization.annotation.XmlWrapped
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * The `InventoryConfiguration` element of S3 for the inventory configuration of a bucket.
 *
 * @property id the `Id` element.
 * @property isEnabled the `IsEnabled` element.
 * @property destination the `Destination` element.
 * @property filter the `Filter` element, or `null` if absent.
 * @property includedObjectVersions the `IncludedObjectVersions` element.
 * @property optionalFields the `Field` elements inside the `OptionalFields` element.
 * @property schedule the `Schedule` element.
 * @since 1.0.0
 */
@Serializable
@SerialName("InventoryConfiguration")
public class InventoryConfiguration(
    @SerialName("Id")
    public val id: String,
    public val isEnabled: Boolean,
    public val destination: InventoryDestination,
    public val filter: InventoryFilter? = null,
    public val includedObjectVersions: String,
    @XmlWrapped("Field")
    public val optionalFields: List<String> = emptyList(),
    public val schedule: InventorySchedule,
) {
    private val identity: List<Any?>
        get() = listOf(
            id,
            isEnabled,
            destination,
            filter,
            includedObjectVersions,
            optionalFields,
            schedule,
        )

    override fun equals(other: Any?): Boolean = other is InventoryConfiguration && other.identity == identity

    override fun hashCode(): Int = identity.hashCode()

    override fun toString(): String = Descriptions.describe(
        name = "InventoryConfiguration",
        parts = listOf(
            "id" to id,
            "isEnabled" to isEnabled,
            "destination" to destination,
            "filter" to filter,
            "includedObjectVersions" to includedObjectVersions,
            "optionalFields" to optionalFields,
            "schedule" to schedule,
        ),
    )
}

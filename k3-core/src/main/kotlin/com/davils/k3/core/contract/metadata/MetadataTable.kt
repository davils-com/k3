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

package com.davils.k3.core.contract.metadata

import com.davils.k3.core.contract.internal.Descriptions
import com.davils.k3.core.model.MetadataTableStatus
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * The `GetBucketMetadataTableConfigurationResult` element of S3 for the metadata tables of a bucket.
 *
 * @property configuration the `MetadataTableConfigurationResult` element.
 * @property status the `Status` element.
 * @property error the `Error` element, or `null` if absent.
 * @since 1.0.0
 */
@Serializable
@SerialName("GetBucketMetadataTableConfigurationResult")
public class MetadataTable(
    @SerialName("MetadataTableConfigurationResult")
    public val configuration: MetadataTableDestination,
    public val status: MetadataTableStatus,
    public val error: MetadataTableError? = null,
) {
    private val identity: List<Any?> get() = listOf(configuration, status, error)

    override fun equals(other: Any?): Boolean = other is MetadataTable && other.identity == identity

    override fun hashCode(): Int = identity.hashCode()

    override fun toString(): String = Descriptions.describe(
        name = "MetadataTable",
        parts = listOf(
            "configuration" to configuration,
            "status" to status,
            "error" to error,
        ),
    )
}

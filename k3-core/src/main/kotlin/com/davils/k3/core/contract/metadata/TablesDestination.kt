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
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * The `S3TablesDestination` element of S3 for the metadata tables of a bucket.
 *
 * @property tableBucketArn the `TableBucketArn` element.
 * @property tableName the `TableName` element.
 * @since 1.0.0
 */
@Serializable
@SerialName("S3TablesDestination")
public class TablesDestination(
    public val tableBucketArn: String,
    public val tableName: String,
) {
    private val identity: List<Any?> get() = listOf(tableBucketArn, tableName)

    override fun equals(other: Any?): Boolean = other is TablesDestination && other.identity == identity

    override fun hashCode(): Int = identity.hashCode()

    override fun toString(): String = Descriptions.describe(
        name = "TablesDestination",
        parts = listOf(
            "tableBucketArn" to tableBucketArn,
            "tableName" to tableName,
        ),
    )
}

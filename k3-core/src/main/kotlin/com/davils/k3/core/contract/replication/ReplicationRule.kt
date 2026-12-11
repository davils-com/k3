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

package com.davils.k3.core.contract.replication

import com.davils.k3.core.contract.common.RuleFilter
import com.davils.k3.core.contract.common.Status
import com.davils.k3.core.contract.internal.Descriptions
import com.davils.k3.core.model.RuleStatus
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * The `Rule` element of S3 for the replication configuration of a bucket.
 *
 * @property id the `ID` element, or `null` if absent.
 * @property priority the `Priority` element, or `null` if absent.
 * @property prefix the `Prefix` element, or `null` if absent.
 * @property filter the `Filter` element, or `null` if absent.
 * @property status the `Status` element.
 * @property sourceSelectionCriteria the `SourceSelectionCriteria` element, or `null` if absent.
 * @property existingObjectReplication the `ExistingObjectReplication` element, or `null` if absent.
 * @property destination the `Destination` element.
 * @property deleteMarkerReplication the `DeleteMarkerReplication` element, or `null` if absent.
 * @since 1.0.0
 */
@Serializable
@SerialName("Rule")
public class ReplicationRule(
    @SerialName("ID")
    public val id: String? = null,
    public val priority: Int? = null,
    public val prefix: String? = null,
    public val filter: RuleFilter? = null,
    public val status: RuleStatus,
    public val sourceSelectionCriteria: SourceSelectionCriteria? = null,
    public val existingObjectReplication: Status? = null,
    public val destination: ReplicationDestination,
    public val deleteMarkerReplication: Status? = null,
) {
    private val identity: List<Any?>
        get() = listOf(
            id,
            priority,
            prefix,
            filter,
            status,
            sourceSelectionCriteria,
            existingObjectReplication,
            destination,
            deleteMarkerReplication,
        )

    override fun equals(other: Any?): Boolean = other is ReplicationRule && other.identity == identity

    override fun hashCode(): Int = identity.hashCode()

    override fun toString(): String = Descriptions.describe(
        name = "ReplicationRule",
        parts = listOf(
            "id" to id,
            "priority" to priority,
            "prefix" to prefix,
            "filter" to filter,
            "status" to status,
            "sourceSelectionCriteria" to sourceSelectionCriteria,
            "existingObjectReplication" to existingObjectReplication,
            "destination" to destination,
            "deleteMarkerReplication" to deleteMarkerReplication,
        ),
    )
}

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

import com.davils.k3.core.contract.internal.Descriptions
import com.davils.k3.core.model.RuleStatus
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * The `Metrics` element of S3 for the replication configuration of a bucket.
 *
 * @property status the `Status` element.
 * @property eventThreshold the `EventThreshold` element, or `null` if absent.
 * @since 1.0.0
 */
@Serializable
@SerialName("Metrics")
public class ReplicationMetrics(
    public val status: RuleStatus,
    public val eventThreshold: ReplicationMinutes? = null,
) {
    private val identity: List<Any?> get() = listOf(status, eventThreshold)

    override fun equals(other: Any?): Boolean = other is ReplicationMetrics && other.identity == identity

    override fun hashCode(): Int = identity.hashCode()

    override fun toString(): String = Descriptions.describe(
        name = "ReplicationMetrics",
        parts = listOf(
            "status" to status,
            "eventThreshold" to eventThreshold,
        ),
    )
}

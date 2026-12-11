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

import com.davils.k3.core.contract.common.Status
import com.davils.k3.core.contract.internal.Descriptions
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * The `SourceSelectionCriteria` element of S3 for the replication configuration of a bucket.
 *
 * @property sseKmsEncryptedObjects the `SseKmsEncryptedObjects` element, or `null` if absent.
 * @property replicaModifications the `ReplicaModifications` element, or `null` if absent.
 * @since 1.0.0
 */
@Serializable
@SerialName("SourceSelectionCriteria")
public class SourceSelectionCriteria(
    @SerialName("SseKmsEncryptedObjects")
    public val sseKmsEncryptedObjects: Status? = null,
    public val replicaModifications: Status? = null,
) {
    private val identity: List<Any?> get() = listOf(sseKmsEncryptedObjects, replicaModifications)

    override fun equals(other: Any?): Boolean = other is SourceSelectionCriteria && other.identity == identity

    override fun hashCode(): Int = identity.hashCode()

    override fun toString(): String = Descriptions.describe(
        name = "SourceSelectionCriteria",
        parts = listOf(
            "sseKmsEncryptedObjects" to sseKmsEncryptedObjects,
            "replicaModifications" to replicaModifications,
        ),
    )
}

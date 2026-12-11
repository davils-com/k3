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
import com.davils.k3.core.model.StorageClass
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * The `Destination` element of S3 for the replication configuration of a bucket.
 *
 * @property bucket the `Bucket` element.
 * @property account the `Account` element, or `null` if absent.
 * @property storageClass the `StorageClass` element, or `null` if absent.
 * @property accessControlTranslation the `AccessControlTranslation` element, or `null` if absent.
 * @property encryptionConfiguration the `EncryptionConfiguration` element, or `null` if absent.
 * @property replicationTime the `ReplicationTime` element, or `null` if absent.
 * @property metrics the `Metrics` element, or `null` if absent.
 * @since 1.0.0
 */
@Serializable
@SerialName("Destination")
public class ReplicationDestination(
    public val bucket: String,
    public val account: String? = null,
    public val storageClass: StorageClass? = null,
    public val accessControlTranslation: AccessControlTranslation? = null,
    public val encryptionConfiguration: ReplicaEncryption? = null,
    public val replicationTime: ReplicationTime? = null,
    public val metrics: ReplicationMetrics? = null,
) {
    private val identity: List<Any?>
        get() = listOf(
            bucket,
            account,
            storageClass,
            accessControlTranslation,
            encryptionConfiguration,
            replicationTime,
            metrics,
        )

    override fun equals(other: Any?): Boolean = other is ReplicationDestination && other.identity == identity

    override fun hashCode(): Int = identity.hashCode()

    override fun toString(): String = Descriptions.describe(
        name = "ReplicationDestination",
        parts = listOf(
            "bucket" to bucket,
            "account" to account,
            "storageClass" to storageClass,
            "accessControlTranslation" to accessControlTranslation,
            "encryptionConfiguration" to encryptionConfiguration,
            "replicationTime" to replicationTime,
            "metrics" to metrics,
        ),
    )
}

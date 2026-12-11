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

package com.davils.k3.core.contract.multipart

import com.davils.k3.core.contract.common.Initiator
import com.davils.k3.core.contract.common.Owner
import com.davils.k3.core.contract.internal.Descriptions
import com.davils.k3.core.contract.internal.InstantSerializer
import com.davils.k3.core.model.ObjectKey
import com.davils.k3.core.model.StorageClass
import com.davils.k3.core.model.UploadId
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlin.time.Instant

/**
 * The `Upload` element of S3 for multipart uploads and copies.
 *
 * @property key the `Key` element.
 * @property uploadId the `UploadId` element.
 * @property initiator the `Initiator` element, or `null` if absent.
 * @property owner the `Owner` element, or `null` if absent.
 * @property storageClass the `StorageClass` element, or `null` if absent.
 * @property initiated the `Initiated` element.
 * @property checksumAlgorithm the `ChecksumAlgorithm` element, or `null` if absent.
 * @property checksumType the `ChecksumType` element, or `null` if absent.
 * @since 1.0.0
 */
@Serializable
@SerialName("Upload")
public class UploadSummary(
    public val key: ObjectKey,
    public val uploadId: UploadId,
    public val initiator: Initiator? = null,
    public val owner: Owner? = null,
    public val storageClass: StorageClass? = null,
    @Serializable(with = InstantSerializer::class)
    public val initiated: Instant,
    public val checksumAlgorithm: String? = null,
    public val checksumType: String? = null,
) {
    private val identity: List<Any?>
        get() = listOf(
            key,
            uploadId,
            initiator,
            owner,
            storageClass,
            initiated,
            checksumAlgorithm,
            checksumType,
        )

    override fun equals(other: Any?): Boolean = other is UploadSummary && other.identity == identity

    override fun hashCode(): Int = identity.hashCode()

    override fun toString(): String = Descriptions.describe(
        name = "UploadSummary",
        parts = listOf(
            "key" to key,
            "uploadId" to uploadId,
            "initiator" to initiator,
            "owner" to owner,
            "storageClass" to storageClass,
            "initiated" to initiated,
            "checksumAlgorithm" to checksumAlgorithm,
            "checksumType" to checksumType,
        ),
    )
}

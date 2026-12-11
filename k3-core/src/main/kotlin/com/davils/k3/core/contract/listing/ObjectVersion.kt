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

package com.davils.k3.core.contract.listing

import com.davils.k3.core.contract.common.Owner
import com.davils.k3.core.contract.internal.Descriptions
import com.davils.k3.core.contract.internal.InstantSerializer
import com.davils.k3.core.model.ETag
import com.davils.k3.core.model.ObjectKey
import com.davils.k3.core.model.StorageClass
import com.davils.k3.core.model.VersionId
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlin.time.Instant

/**
 * The `Version` element of S3 for the listing of objects and versions.
 *
 * @property key the `Key` element.
 * @property versionId the `VersionId` element.
 * @property isLatest the `IsLatest` element.
 * @property lastModified the `LastModified` element.
 * @property eTag the `ETag` element, or `null` if absent.
 * @property size the `Size` element, or `null` if absent.
 * @property storageClass the `StorageClass` element, or `null` if absent.
 * @property owner the `Owner` element, or `null` if absent.
 * @property checksumAlgorithms the `ChecksumAlgorithm` elements.
 * @property checksumType the `ChecksumType` element, or `null` if absent.
 * @property restoreStatus the `RestoreStatus` element, or `null` if absent.
 * @since 1.0.0
 */
@Serializable
@SerialName("Version")
public class ObjectVersion(
    public val key: ObjectKey,
    public val versionId: VersionId,
    public val isLatest: Boolean,
    @Serializable(with = InstantSerializer::class)
    public val lastModified: Instant,
    public val eTag: ETag? = null,
    public val size: Long? = null,
    public val storageClass: StorageClass? = null,
    public val owner: Owner? = null,
    @SerialName("ChecksumAlgorithm")
    public val checksumAlgorithms: List<String> = emptyList(),
    public val checksumType: String? = null,
    public val restoreStatus: RestoreStatus? = null,
) {
    private val identity: List<Any?>
        get() = listOf(
            key,
            versionId,
            isLatest,
            lastModified,
            eTag,
            size,
            storageClass,
            owner,
            checksumAlgorithms,
            checksumType,
            restoreStatus,
        )

    override fun equals(other: Any?): Boolean = other is ObjectVersion && other.identity == identity

    override fun hashCode(): Int = identity.hashCode()

    override fun toString(): String = Descriptions.describe(
        name = "ObjectVersion",
        parts = listOf(
            "key" to key,
            "versionId" to versionId,
            "isLatest" to isLatest,
            "lastModified" to lastModified,
            "eTag" to eTag,
            "size" to size,
            "storageClass" to storageClass,
            "owner" to owner,
            "checksumAlgorithms" to checksumAlgorithms,
            "checksumType" to checksumType,
            "restoreStatus" to restoreStatus,
        ),
    )
}

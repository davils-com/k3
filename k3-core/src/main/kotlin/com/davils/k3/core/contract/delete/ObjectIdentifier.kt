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

package com.davils.k3.core.contract.delete

import com.davils.k3.core.contract.internal.Descriptions
import com.davils.k3.core.contract.internal.InstantSerializer
import com.davils.k3.core.model.ETag
import com.davils.k3.core.model.ObjectKey
import com.davils.k3.core.model.VersionId
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlin.time.Instant

/**
 * The `Object` element of S3 for the deletion of many objects at once.
 *
 * @property key the `Key` element.
 * @property versionId the `VersionId` element, or `null` if absent.
 * @property eTag the `ETag` element, or `null` if absent.
 * @property lastModifiedTime the `LastModifiedTime` element, or `null` if absent.
 * @property size the `Size` element, or `null` if absent.
 * @since 1.0.0
 */
@Serializable
@SerialName("Object")
public class ObjectIdentifier(
    public val key: ObjectKey,
    public val versionId: VersionId? = null,
    public val eTag: ETag? = null,
    @Serializable(with = InstantSerializer::class)
    public val lastModifiedTime: Instant? = null,
    public val size: Long? = null,
) {
    private val identity: List<Any?> get() = listOf(key, versionId, eTag, lastModifiedTime, size)

    override fun equals(other: Any?): Boolean = other is ObjectIdentifier && other.identity == identity

    override fun hashCode(): Int = identity.hashCode()

    override fun toString(): String = Descriptions.describe(
        name = "ObjectIdentifier",
        parts = listOf(
            "key" to key,
            "versionId" to versionId,
            "eTag" to eTag,
            "lastModifiedTime" to lastModifiedTime,
            "size" to size,
        ),
    )
}

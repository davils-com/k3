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

package com.davils.k3.core.contract.attributes

import com.davils.k3.core.contract.common.ChecksumValues
import com.davils.k3.core.contract.internal.Descriptions
import com.davils.k3.core.model.ETag
import com.davils.k3.core.model.StorageClass
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * The `GetObjectAttributesResponse` element of S3 for the attributes of an object.
 *
 * @property eTag the `ETag` element, or `null` if absent.
 * @property checksum the `Checksum` element, or `null` if absent.
 * @property objectParts the `ObjectParts` element, or `null` if absent.
 * @property storageClass the `StorageClass` element, or `null` if absent.
 * @property objectSize the `ObjectSize` element, or `null` if absent.
 * @since 1.0.0
 */
@Serializable
@SerialName("GetObjectAttributesResponse")
public class ObjectAttributes(
    public val eTag: ETag? = null,
    public val checksum: ChecksumValues? = null,
    public val objectParts: ObjectParts? = null,
    public val storageClass: StorageClass? = null,
    public val objectSize: Long? = null,
) {
    private val identity: List<Any?> get() = listOf(eTag, checksum, objectParts, storageClass, objectSize)

    override fun equals(other: Any?): Boolean = other is ObjectAttributes && other.identity == identity

    override fun hashCode(): Int = identity.hashCode()

    override fun toString(): String = Descriptions.describe(
        name = "ObjectAttributes",
        parts = listOf(
            "eTag" to eTag,
            "checksum" to checksum,
            "objectParts" to objectParts,
            "storageClass" to storageClass,
            "objectSize" to objectSize,
        ),
    )
}

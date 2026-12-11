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

import com.davils.k3.core.contract.internal.Descriptions
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * The `ObjectParts` element of S3 for the attributes of an object.
 *
 * @property totalPartsCount the `PartsCount` element, or `null` if absent.
 * @property partNumberMarker the `PartNumberMarker` element, or `null` if absent.
 * @property nextPartNumberMarker the `NextPartNumberMarker` element, or `null` if absent.
 * @property maxParts the `MaxParts` element, or `null` if absent.
 * @property isTruncated the `IsTruncated` element, or `null` if absent.
 * @property parts the `Part` elements.
 * @since 1.0.0
 */
@Serializable
@SerialName("ObjectParts")
public class ObjectParts(
    @SerialName("PartsCount")
    public val totalPartsCount: Int? = null,
    public val partNumberMarker: Int? = null,
    public val nextPartNumberMarker: Int? = null,
    public val maxParts: Int? = null,
    public val isTruncated: Boolean? = null,
    @SerialName("Part")
    public val parts: List<ObjectPart> = emptyList(),
) {
    private val identity: List<Any?>
        get() = listOf(
            totalPartsCount,
            partNumberMarker,
            nextPartNumberMarker,
            maxParts,
            isTruncated,
            parts,
        )

    override fun equals(other: Any?): Boolean = other is ObjectParts && other.identity == identity

    override fun hashCode(): Int = identity.hashCode()

    override fun toString(): String = Descriptions.describe(
        name = "ObjectParts",
        parts = listOf(
            "totalPartsCount" to totalPartsCount,
            "partNumberMarker" to partNumberMarker,
            "nextPartNumberMarker" to nextPartNumberMarker,
            "maxParts" to maxParts,
            "isTruncated" to isTruncated,
            "parts" to parts,
        ),
    )
}

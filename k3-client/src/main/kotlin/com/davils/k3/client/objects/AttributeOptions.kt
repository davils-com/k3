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

package com.davils.k3.client.objects

import com.davils.k3.client.internal.Descriptions
import com.davils.k3.core.encryption.Encryption
import com.davils.k3.core.model.VersionId

/**
 * Which attributes of an object to read.
 *
 * @property versionId the version, or `null` for the current one.
 * @property maximumParts at most this many parts of a multipart object, from 1 to 1000, or `null` for the default
 *   of S3.
 * @property partNumberMarker the parts after this number, or `null` from the first.
 * @property customerKey the key the object is encrypted with by the customer, or `null`.
 * @throws IllegalArgumentException if [maximumParts] or [partNumberMarker] is out of range.
 * @since 1.0.0
 */
public class AttributeOptions(
    public val versionId: VersionId? = null,
    public val maximumParts: Int? = null,
    public val partNumberMarker: Int? = null,
    public val customerKey: Encryption.CustomerKey? = null,
) {
    private val identity: List<Any?> get() = listOf(versionId, maximumParts, partNumberMarker, customerKey)

    init {
        require(maximumParts == null || maximumParts in PARTS) { "At most 1 to 1000 parts are read at once" }
        require(partNumberMarker == null || partNumberMarker >= 0) { "A part number marker is not negative" }
    }

    override fun equals(other: Any?): Boolean = other is AttributeOptions && other.identity == identity

    override fun hashCode(): Int = identity.hashCode()

    override fun toString(): String = Descriptions.describe(
        "AttributeOptions",
        "versionId" to versionId?.value,
        "maximumParts" to maximumParts,
        "partNumberMarker" to partNumberMarker,
    )

    private companion object {
        private val PARTS: IntRange = 1..1_000
    }
}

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
import com.davils.k3.core.model.ObjectKey
import com.davils.k3.core.model.VersionId
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * The `Deleted` element of S3 for the deletion of many objects at once.
 *
 * @property key the `Key` element, or `null` if absent.
 * @property versionId the `VersionId` element, or `null` if absent.
 * @property isDeleteMarker the `DeleteMarker` element, or `null` if absent.
 * @property deleteMarkerVersionId the `DeleteMarkerVersionId` element, or `null` if absent.
 * @since 1.0.0
 */
@Serializable
@SerialName("Deleted")
public class DeletedEntry(
    public val key: ObjectKey? = null,
    public val versionId: VersionId? = null,
    @SerialName("DeleteMarker")
    public val isDeleteMarker: Boolean? = null,
    public val deleteMarkerVersionId: VersionId? = null,
) {
    private val identity: List<Any?> get() = listOf(key, versionId, isDeleteMarker, deleteMarkerVersionId)

    override fun equals(other: Any?): Boolean = other is DeletedEntry && other.identity == identity

    override fun hashCode(): Int = identity.hashCode()

    override fun toString(): String = Descriptions.describe(
        name = "DeletedEntry",
        parts = listOf(
            "key" to key,
            "versionId" to versionId,
            "isDeleteMarker" to isDeleteMarker,
            "deleteMarkerVersionId" to deleteMarkerVersionId,
        ),
    )
}

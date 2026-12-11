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
import com.davils.k3.core.model.ObjectKey
import com.davils.k3.core.model.VersionId
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlin.time.Instant

/**
 * The `DeleteMarker` element of S3 for the listing of objects and versions.
 *
 * @property key the `Key` element.
 * @property versionId the `VersionId` element.
 * @property isLatest the `IsLatest` element.
 * @property lastModified the `LastModified` element.
 * @property owner the `Owner` element, or `null` if absent.
 * @since 1.0.0
 */
@Serializable
@SerialName("DeleteMarker")
public class DeleteMarkerEntry(
    public val key: ObjectKey,
    public val versionId: VersionId,
    public val isLatest: Boolean,
    @Serializable(with = InstantSerializer::class)
    public val lastModified: Instant,
    public val owner: Owner? = null,
) {
    private val identity: List<Any?> get() = listOf(key, versionId, isLatest, lastModified, owner)

    override fun equals(other: Any?): Boolean = other is DeleteMarkerEntry && other.identity == identity

    override fun hashCode(): Int = identity.hashCode()

    override fun toString(): String = Descriptions.describe(
        name = "DeleteMarkerEntry",
        parts = listOf(
            "key" to key,
            "versionId" to versionId,
            "isLatest" to isLatest,
            "lastModified" to lastModified,
            "owner" to owner,
        ),
    )
}

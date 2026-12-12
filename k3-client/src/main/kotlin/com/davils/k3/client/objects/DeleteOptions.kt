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
import com.davils.k3.core.model.ETag
import com.davils.k3.core.model.VersionId

/**
 * How an object is deleted.
 *
 * @property versionId the version to delete for good, or `null` to delete the current one, which leaves a delete
 *   marker in a versioned bucket.
 * @property ifMatch the entity tag the object must still have, or `null`.
 * @property isGovernanceBypassed whether a retention in governance mode is bypassed, which needs its own permission.
 * @since 1.0.0
 */
public class DeleteOptions(
    public val versionId: VersionId? = null,
    public val ifMatch: ETag? = null,
    public val isGovernanceBypassed: Boolean = false,
) {
    private val identity: List<Any?> get() = listOf(versionId, ifMatch, isGovernanceBypassed)

    override fun equals(other: Any?): Boolean = other is DeleteOptions && other.identity == identity

    override fun hashCode(): Int = identity.hashCode()

    override fun toString(): String = Descriptions.describe(
        "DeleteOptions",
        "versionId" to versionId?.value,
        "ifMatch" to ifMatch?.value,
        "isGovernanceBypassed" to isGovernanceBypassed,
    )
}

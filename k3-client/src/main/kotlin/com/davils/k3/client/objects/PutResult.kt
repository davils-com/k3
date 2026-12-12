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
import com.davils.k3.core.checksum.Checksum
import com.davils.k3.core.model.ETag
import com.davils.k3.core.model.VersionId

/**
 * What S3 answered to a write.
 *
 * @property eTag the entity tag of the object, or `null` if S3 sent none.
 * @property versionId the version, or `null` if the bucket is not versioned.
 * @property checksum the checksum S3 computed, or `null` if it sent none.
 * @since 1.0.0
 */
public class PutResult(public val eTag: ETag?, public val versionId: VersionId?, public val checksum: Checksum?) {
    private val identity: List<Any?> get() = listOf(eTag, versionId, checksum)

    override fun equals(other: Any?): Boolean = other is PutResult && other.identity == identity

    override fun hashCode(): Int = identity.hashCode()

    override fun toString(): String = Descriptions.describe(
        "PutResult",
        "eTag" to eTag?.value,
        "versionId" to versionId?.value,
        "checksum" to checksum,
    )
}

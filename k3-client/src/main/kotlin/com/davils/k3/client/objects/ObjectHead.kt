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
import com.davils.k3.core.model.Metadata
import com.davils.k3.core.model.ObjectKey
import com.davils.k3.core.model.StorageClass
import com.davils.k3.core.model.VersionId
import com.davils.kapi.runtime.core.negotiation.MediaType
import com.davils.kore.core.annotation.DavilsInternal
import com.davils.kore.core.collection.immutableList
import kotlin.time.Instant

/**
 * What S3 tells about an object without its content. A header S3 sent in a form K3 does not accept is left out
 * rather than guessed.
 *
 * @property key the key.
 * @property size the size of the whole object in bytes, also for a read of a range.
 * @property eTag the entity tag, or `null`.
 * @property lastModified when the object was last written, or `null`.
 * @property mediaType the media type, or `null`.
 * @property metadata the user metadata.
 * @property versionId the version, or `null` if the bucket is not versioned.
 * @property storageClass the storage class, or `null` for `STANDARD`.
 * @param checksums the checksums S3 sent, when the read asked for them.
 * @property parts the number of parts of a multipart object, or `null`.
 * @property lock the object lock, or `null`.
 * @property tagCount the number of tags, or `null`.
 * @since 1.0.0
 */
@OptIn(DavilsInternal::class)
public class ObjectHead(
    public val key: ObjectKey,
    public val size: Long,
    public val eTag: ETag?,
    public val lastModified: Instant?,
    public val mediaType: MediaType?,
    public val metadata: Metadata,
    public val versionId: VersionId?,
    public val storageClass: StorageClass?,
    checksums: List<Checksum>,
    public val parts: Int?,
    public val lock: ObjectLock?,
    public val tagCount: Int?,
) {
    /**
     * The checksums S3 sent, when the read asked for them.
     *
     * @since 1.0.0
     */
    public val checksums: List<Checksum> = checksums.immutableList()

    private val identity: List<Any?>
        get() = listOf(
            key, size, eTag, lastModified, mediaType, metadata, versionId, storageClass, checksums, parts, lock,
            tagCount,
        )

    override fun equals(other: Any?): Boolean = other is ObjectHead && other.identity == identity

    override fun hashCode(): Int = identity.hashCode()

    override fun toString(): String = Descriptions.describe(
        "ObjectHead",
        "size" to size,
        "eTag" to eTag?.value,
        "versionId" to versionId?.value,
        "metadata" to metadata,
    )
}

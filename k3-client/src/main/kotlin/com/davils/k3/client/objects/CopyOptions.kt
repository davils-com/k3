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
import com.davils.k3.core.checksum.ChecksumAlgorithm
import com.davils.k3.core.contract.common.Tag
import com.davils.k3.core.encryption.Encryption
import com.davils.k3.core.model.Metadata
import com.davils.k3.core.model.StorageClass
import com.davils.kore.core.annotation.DavilsInternal
import com.davils.kore.core.collection.immutableList

/**
 * How an object is copied.
 *
 * @property metadata the metadata of the copy, or `null` to keep the metadata of the source.
 * @param tags the tags of the copy, or `null` to keep the tags of the source.
 * @property storageClass the storage class, or `null` for the default of the bucket.
 * @property encryption the server-side encryption of the copy, or `null` for the default of the bucket.
 * @property checksum the checksum S3 computes for the copy, or `null` to keep the algorithm of the source.
 * @property lock the object lock of the copy, or `null`.
 * @since 1.0.0
 */
@OptIn(DavilsInternal::class)
public class CopyOptions(
    public val metadata: Metadata? = null,
    tags: List<Tag>? = null,
    public val storageClass: StorageClass? = null,
    public val encryption: Encryption? = null,
    public val checksum: ChecksumAlgorithm? = null,
    public val lock: ObjectLock? = null,
) {
    /**
     * The tags of the copy, or `null` to keep the tags of the source.
     *
     * @since 1.0.0
     */
    public val tags: List<Tag>? = tags?.immutableList()

    private val identity: List<Any?> get() = listOf(metadata, tags, storageClass, encryption, checksum, lock)

    override fun equals(other: Any?): Boolean = other is CopyOptions && other.identity == identity

    override fun hashCode(): Int = identity.hashCode()

    override fun toString(): String = Descriptions.describe(
        "CopyOptions",
        "metadata" to metadata,
        "tags" to tags?.size,
        "storageClass" to storageClass?.value,
        "checksum" to checksum,
    )
}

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
import com.davils.k3.core.model.ETag
import com.davils.k3.core.model.Metadata
import com.davils.k3.core.model.StorageClass
import com.davils.kore.core.annotation.DavilsInternal
import com.davils.kore.core.collection.immutableList

/**
 * How an object is written.
 *
 * Metadata and the values of the text headers are sent as HTTP header values and must be visible ASCII; a value
 * outside it fails the call with `Failure.Refused` before anything is sent.
 *
 * @property metadata the user metadata.
 * @param tags the tags.
 * @property storageClass the storage class, or `null` for the default of the bucket.
 * @property encryption the server-side encryption, or `null` for the default of the bucket.
 * @property checksum the checksum S3 verifies and keeps with the object; every upload carries one.
 * @property isCreateOnly whether the write fails with `PreconditionFailed` if the key already exists.
 * @property ifMatch the entity tag the object must still have, or `null`.
 * @property cacheControl the `Cache-Control` of the object, or `null`.
 * @property contentDisposition the `Content-Disposition` of the object, or `null`.
 * @property contentEncoding the `Content-Encoding` of the object, or `null`.
 * @property contentLanguage the `Content-Language` of the object, or `null`.
 * @property lock the object lock, or `null`.
 * @since 1.0.0
 */
@OptIn(DavilsInternal::class)
public class PutOptions(
    public val metadata: Metadata = Metadata.None,
    tags: List<Tag> = emptyList(),
    public val storageClass: StorageClass? = null,
    public val encryption: Encryption? = null,
    public val checksum: ChecksumAlgorithm = ChecksumAlgorithm.Crc32c,
    public val isCreateOnly: Boolean = false,
    public val ifMatch: ETag? = null,
    public val cacheControl: String? = null,
    public val contentDisposition: String? = null,
    public val contentEncoding: String? = null,
    public val contentLanguage: String? = null,
    public val lock: ObjectLock? = null,
) {
    /**
     * The tags.
     *
     * @since 1.0.0
     */
    public val tags: List<Tag> = tags.immutableList()

    private val identity: List<Any?>
        get() = listOf(
            metadata, tags, storageClass, encryption, checksum, isCreateOnly, ifMatch, cacheControl,
            contentDisposition, contentEncoding, contentLanguage, lock,
        )

    override fun equals(other: Any?): Boolean = other is PutOptions && other.identity == identity

    override fun hashCode(): Int = identity.hashCode()

    override fun toString(): String = Descriptions.describe(
        "PutOptions",
        "metadata" to metadata,
        "tags" to tags.size,
        "storageClass" to storageClass?.value,
        "checksum" to checksum,
        "isCreateOnly" to isCreateOnly,
    )
}

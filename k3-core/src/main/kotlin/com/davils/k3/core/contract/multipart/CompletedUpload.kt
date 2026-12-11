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

package com.davils.k3.core.contract.multipart

import com.davils.k3.core.contract.internal.Descriptions
import com.davils.k3.core.model.BucketName
import com.davils.k3.core.model.ETag
import com.davils.k3.core.model.ObjectKey
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * The `CompleteMultipartUploadResult` element of S3 for multipart uploads and copies.
 *
 * @property location the `Location` element, or `null` if absent.
 * @property bucket the `Bucket` element, or `null` if absent.
 * @property key the `Key` element, or `null` if absent.
 * @property eTag the `ETag` element, or `null` if absent.
 * @property checksumCrc32 the `ChecksumCRC32` element, or `null` if absent.
 * @property checksumCrc32c the `ChecksumCRC32C` element, or `null` if absent.
 * @property checksumCrc64Nvme the `ChecksumCRC64NVME` element, or `null` if absent.
 * @property checksumSha1 the `ChecksumSHA1` element, or `null` if absent.
 * @property checksumSha256 the `ChecksumSHA256` element, or `null` if absent.
 * @property checksumType the `ChecksumType` element, or `null` if absent.
 * @since 1.0.0
 */
@Serializable
@SerialName("CompleteMultipartUploadResult")
public class CompletedUpload(
    public val location: String? = null,
    public val bucket: BucketName? = null,
    public val key: ObjectKey? = null,
    public val eTag: ETag? = null,
    @SerialName("ChecksumCRC32")
    public val checksumCrc32: String? = null,
    @SerialName("ChecksumCRC32C")
    public val checksumCrc32c: String? = null,
    @SerialName("ChecksumCRC64NVME")
    public val checksumCrc64Nvme: String? = null,
    @SerialName("ChecksumSHA1")
    public val checksumSha1: String? = null,
    @SerialName("ChecksumSHA256")
    public val checksumSha256: String? = null,
    public val checksumType: String? = null,
) {
    private val identity: List<Any?>
        get() = listOf(
            location,
            bucket,
            key,
            eTag,
            checksumCrc32,
            checksumCrc32c,
            checksumCrc64Nvme,
            checksumSha1,
            checksumSha256,
            checksumType,
        )

    override fun equals(other: Any?): Boolean = other is CompletedUpload && other.identity == identity

    override fun hashCode(): Int = identity.hashCode()

    override fun toString(): String = Descriptions.describe(
        name = "CompletedUpload",
        parts = listOf(
            "location" to location,
            "bucket" to bucket,
            "key" to key,
            "eTag" to eTag,
            "checksumCrc32" to checksumCrc32,
            "checksumCrc32c" to checksumCrc32c,
            "checksumCrc64Nvme" to checksumCrc64Nvme,
            "checksumSha1" to checksumSha1,
            "checksumSha256" to checksumSha256,
            "checksumType" to checksumType,
        ),
    )
}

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
import com.davils.k3.core.contract.internal.InstantSerializer
import com.davils.k3.core.model.ETag
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlin.time.Instant

/**
 * The `Part` element of S3 for multipart uploads and copies.
 *
 * @property partNumber the `PartNumber` element.
 * @property lastModified the `LastModified` element, or `null` if absent.
 * @property eTag the `ETag` element.
 * @property size the `Size` element.
 * @property checksumCrc32 the `ChecksumCRC32` element, or `null` if absent.
 * @property checksumCrc32c the `ChecksumCRC32C` element, or `null` if absent.
 * @property checksumCrc64Nvme the `ChecksumCRC64NVME` element, or `null` if absent.
 * @property checksumSha1 the `ChecksumSHA1` element, or `null` if absent.
 * @property checksumSha256 the `ChecksumSHA256` element, or `null` if absent.
 * @since 1.0.0
 */
@Serializable
@SerialName("Part")
public class PartSummary(
    public val partNumber: Int,
    @Serializable(with = InstantSerializer::class)
    public val lastModified: Instant? = null,
    public val eTag: ETag,
    public val size: Long,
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
) {
    private val identity: List<Any?>
        get() = listOf(
            partNumber,
            lastModified,
            eTag,
            size,
            checksumCrc32,
            checksumCrc32c,
            checksumCrc64Nvme,
            checksumSha1,
            checksumSha256,
        )

    override fun equals(other: Any?): Boolean = other is PartSummary && other.identity == identity

    override fun hashCode(): Int = identity.hashCode()

    override fun toString(): String = Descriptions.describe(
        name = "PartSummary",
        parts = listOf(
            "partNumber" to partNumber,
            "lastModified" to lastModified,
            "eTag" to eTag,
            "size" to size,
            "checksumCrc32" to checksumCrc32,
            "checksumCrc32c" to checksumCrc32c,
            "checksumCrc64Nvme" to checksumCrc64Nvme,
            "checksumSha1" to checksumSha1,
            "checksumSha256" to checksumSha256,
        ),
    )
}

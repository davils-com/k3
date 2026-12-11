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
import com.davils.k3.core.contract.listing.CommonPrefix
import com.davils.k3.core.model.BucketName
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * The `ListMultipartUploadsResult` element of S3 for multipart uploads and copies.
 *
 * @property bucket the `Bucket` element.
 * @property keyMarker the `KeyMarker` element, or `null` if absent.
 * @property uploadIdMarker the `UploadIdMarker` element, or `null` if absent.
 * @property nextKeyMarker the `NextKeyMarker` element, or `null` if absent.
 * @property nextUploadIdMarker the `NextUploadIdMarker` element, or `null` if absent.
 * @property prefix the `Prefix` element, or `null` if absent.
 * @property delimiter the `Delimiter` element, or `null` if absent.
 * @property maxUploads the `MaxUploads` element, or `null` if absent.
 * @property isTruncated the `IsTruncated` element, or `null` if absent.
 * @property encodingType the `EncodingType` element, or `null` if absent.
 * @property uploads the `Upload` elements.
 * @property commonPrefixes the `CommonPrefixes` elements.
 * @since 1.0.0
 */
@Serializable
@SerialName("ListMultipartUploadsResult")
public class UploadListing(
    public val bucket: BucketName,
    public val keyMarker: String? = null,
    public val uploadIdMarker: String? = null,
    public val nextKeyMarker: String? = null,
    public val nextUploadIdMarker: String? = null,
    public val prefix: String? = null,
    public val delimiter: String? = null,
    public val maxUploads: Int? = null,
    public val isTruncated: Boolean? = null,
    public val encodingType: String? = null,
    @SerialName("Upload")
    public val uploads: List<UploadSummary> = emptyList(),
    @SerialName("CommonPrefixes")
    public val commonPrefixes: List<CommonPrefix> = emptyList(),
) {
    private val identity: List<Any?>
        get() = listOf(
            bucket,
            keyMarker,
            uploadIdMarker,
            nextKeyMarker,
            nextUploadIdMarker,
            prefix,
            delimiter,
            maxUploads,
            isTruncated,
            encodingType,
            uploads,
            commonPrefixes,
        )

    override fun equals(other: Any?): Boolean = other is UploadListing && other.identity == identity

    override fun hashCode(): Int = identity.hashCode()

    override fun toString(): String = Descriptions.describe(
        name = "UploadListing",
        parts = listOf(
            "bucket" to bucket,
            "keyMarker" to keyMarker,
            "uploadIdMarker" to uploadIdMarker,
            "nextKeyMarker" to nextKeyMarker,
            "nextUploadIdMarker" to nextUploadIdMarker,
            "prefix" to prefix,
            "delimiter" to delimiter,
            "maxUploads" to maxUploads,
            "isTruncated" to isTruncated,
            "encodingType" to encodingType,
            "uploads" to uploads,
            "commonPrefixes" to commonPrefixes,
        ),
    )
}

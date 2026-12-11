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

import com.davils.k3.core.contract.internal.Descriptions
import com.davils.k3.core.model.BucketName
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * The `ListBucketResult` element of S3 for the listing of objects and versions.
 *
 * @property name the `Name` element.
 * @property prefix the `Prefix` element, or `null` if absent.
 * @property delimiter the `Delimiter` element, or `null` if absent.
 * @property maxKeys the `MaxKeys` element, or `null` if absent.
 * @property encodingType the `EncodingType` element, or `null` if absent.
 * @property keyCount the `KeyCount` element, or `null` if absent.
 * @property isTruncated the `IsTruncated` element, or `null` if absent.
 * @property marker the `Marker` element, or `null` if absent.
 * @property nextMarker the `NextMarker` element, or `null` if absent.
 * @property continuationToken the `ContinuationToken` element, or `null` if absent.
 * @property nextContinuationToken the `NextContinuationToken` element, or `null` if absent.
 * @property startAfter the `StartAfter` element, or `null` if absent.
 * @property contents the `Contents` elements.
 * @property commonPrefixes the `CommonPrefixes` elements.
 * @since 1.0.0
 */
@Serializable
@SerialName("ListBucketResult")
public class ObjectListing(
    public val name: BucketName,
    public val prefix: String? = null,
    public val delimiter: String? = null,
    public val maxKeys: Int? = null,
    public val encodingType: String? = null,
    public val keyCount: Int? = null,
    public val isTruncated: Boolean? = null,
    public val marker: String? = null,
    public val nextMarker: String? = null,
    public val continuationToken: String? = null,
    public val nextContinuationToken: String? = null,
    public val startAfter: String? = null,
    @SerialName("Contents")
    public val contents: List<ObjectSummary> = emptyList(),
    @SerialName("CommonPrefixes")
    public val commonPrefixes: List<CommonPrefix> = emptyList(),
) {
    private val identity: List<Any?>
        get() = listOf(
            name,
            prefix,
            delimiter,
            maxKeys,
            encodingType,
            keyCount,
            isTruncated,
            marker,
            nextMarker,
            continuationToken,
            nextContinuationToken,
            startAfter,
            contents,
            commonPrefixes,
        )

    override fun equals(other: Any?): Boolean = other is ObjectListing && other.identity == identity

    override fun hashCode(): Int = identity.hashCode()

    override fun toString(): String = Descriptions.describe(
        name = "ObjectListing",
        parts = listOf(
            "name" to name,
            "prefix" to prefix,
            "delimiter" to delimiter,
            "maxKeys" to maxKeys,
            "encodingType" to encodingType,
            "keyCount" to keyCount,
            "isTruncated" to isTruncated,
            "marker" to marker,
            "nextMarker" to nextMarker,
            "continuationToken" to continuationToken,
            "nextContinuationToken" to nextContinuationToken,
            "startAfter" to startAfter,
            "contents" to contents,
            "commonPrefixes" to commonPrefixes,
        ),
    )
}

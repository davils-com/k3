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
 * The `ListVersionsResult` element of S3 for the listing of objects and versions.
 *
 * @property name the `Name` element.
 * @property prefix the `Prefix` element, or `null` if absent.
 * @property keyMarker the `KeyMarker` element, or `null` if absent.
 * @property versionIdMarker the `VersionIdMarker` element, or `null` if absent.
 * @property nextKeyMarker the `NextKeyMarker` element, or `null` if absent.
 * @property nextVersionIdMarker the `NextVersionIdMarker` element, or `null` if absent.
 * @property maxKeys the `MaxKeys` element, or `null` if absent.
 * @property delimiter the `Delimiter` element, or `null` if absent.
 * @property isTruncated the `IsTruncated` element, or `null` if absent.
 * @property encodingType the `EncodingType` element, or `null` if absent.
 * @property versions the `Version` elements.
 * @property deleteMarkers the `DeleteMarker` elements.
 * @property commonPrefixes the `CommonPrefixes` elements.
 * @since 1.0.0
 */
@Serializable
@SerialName("ListVersionsResult")
public class VersionListing(
    public val name: BucketName,
    public val prefix: String? = null,
    public val keyMarker: String? = null,
    public val versionIdMarker: String? = null,
    public val nextKeyMarker: String? = null,
    public val nextVersionIdMarker: String? = null,
    public val maxKeys: Int? = null,
    public val delimiter: String? = null,
    public val isTruncated: Boolean? = null,
    public val encodingType: String? = null,
    @SerialName("Version")
    public val versions: List<ObjectVersion> = emptyList(),
    @SerialName("DeleteMarker")
    public val deleteMarkers: List<DeleteMarkerEntry> = emptyList(),
    @SerialName("CommonPrefixes")
    public val commonPrefixes: List<CommonPrefix> = emptyList(),
) {
    private val identity: List<Any?>
        get() = listOf(
            name,
            prefix,
            keyMarker,
            versionIdMarker,
            nextKeyMarker,
            nextVersionIdMarker,
            maxKeys,
            delimiter,
            isTruncated,
            encodingType,
            versions,
            deleteMarkers,
            commonPrefixes,
        )

    override fun equals(other: Any?): Boolean = other is VersionListing && other.identity == identity

    override fun hashCode(): Int = identity.hashCode()

    override fun toString(): String = Descriptions.describe(
        name = "VersionListing",
        parts = listOf(
            "name" to name,
            "prefix" to prefix,
            "keyMarker" to keyMarker,
            "versionIdMarker" to versionIdMarker,
            "nextKeyMarker" to nextKeyMarker,
            "nextVersionIdMarker" to nextVersionIdMarker,
            "maxKeys" to maxKeys,
            "delimiter" to delimiter,
            "isTruncated" to isTruncated,
            "encodingType" to encodingType,
            "versions" to versions,
            "deleteMarkers" to deleteMarkers,
            "commonPrefixes" to commonPrefixes,
        ),
    )
}

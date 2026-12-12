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

package com.davils.k3.client.internal.engine

import com.davils.k3.core.contract.listing.DeleteMarkerEntry
import com.davils.k3.core.contract.listing.ObjectSummary
import com.davils.k3.core.contract.listing.ObjectVersion
import com.davils.k3.core.contract.multipart.UploadSummary
import com.davils.k3.core.failure.Failure
import com.davils.k3.core.model.ObjectKey
import com.davils.kore.core.failure.isolated
import com.davils.kore.core.outcome.Outcome
import java.net.URLDecoder

internal object ListingKeys {
    const val ENCODING: String = "url"

    private const val UNREADABLE: String = "S3 named a key that is not percent-encoded correctly"

    fun text(text: String, encodingType: String?): String? {
        if (encodingType != ENCODING) return text
        return isolated { URLDecoder.decode(text, Charsets.UTF_8) }.getOrNull()
    }

    fun key(key: ObjectKey, encodingType: String?): ObjectKey? =
        text(key.value, encodingType)?.let(ObjectKey::parseOrNull)

    fun summary(summary: ObjectSummary, encodingType: String?): ObjectSummary? =
        key(summary.key, encodingType)?.let { decoded ->
            ObjectSummary(
                key = decoded,
                lastModified = summary.lastModified,
                eTag = summary.eTag,
                size = summary.size,
                storageClass = summary.storageClass,
                owner = summary.owner,
                checksumAlgorithms = summary.checksumAlgorithms,
                checksumType = summary.checksumType,
                restoreStatus = summary.restoreStatus,
            )
        }

    fun version(version: ObjectVersion, encodingType: String?): ObjectVersion? =
        key(version.key, encodingType)?.let { decoded ->
            ObjectVersion(
                key = decoded,
                versionId = version.versionId,
                isLatest = version.isLatest,
                lastModified = version.lastModified,
                eTag = version.eTag,
                size = version.size,
                storageClass = version.storageClass,
                owner = version.owner,
                checksumAlgorithms = version.checksumAlgorithms,
                checksumType = version.checksumType,
                restoreStatus = version.restoreStatus,
            )
        }

    fun marker(marker: DeleteMarkerEntry, encodingType: String?): DeleteMarkerEntry? =
        key(marker.key, encodingType)?.let { decoded ->
            DeleteMarkerEntry(
                key = decoded,
                versionId = marker.versionId,
                isLatest = marker.isLatest,
                lastModified = marker.lastModified,
                owner = marker.owner,
            )
        }

    fun upload(summary: UploadSummary, encodingType: String?): UploadSummary? =
        key(summary.key, encodingType)?.let { decoded ->
            UploadSummary(
                key = decoded,
                uploadId = summary.uploadId,
                initiator = summary.initiator,
                owner = summary.owner,
                storageClass = summary.storageClass,
                initiated = summary.initiated,
                checksumAlgorithm = summary.checksumAlgorithm,
                checksumType = summary.checksumType,
            )
        }

    fun <T> all(items: List<T?>): Outcome<List<T>, Failure> {
        val present = items.filterNotNull()
        if (present.size == items.size) return Outcome.Success(present)
        return Outcome.Failure(Failure.Malformed(UNREADABLE))
    }
}

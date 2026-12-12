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

import com.davils.k3.auth.request.Method
import com.davils.k3.auth.request.QueryParameter
import com.davils.k3.client.internal.execution.Executor
import com.davils.k3.client.internal.execution.Request
import com.davils.k3.client.internal.execution.Safety
import com.davils.k3.client.objects.ListEntry
import com.davils.k3.client.objects.ListOptions
import com.davils.k3.client.objects.VersionEntry
import com.davils.k3.core.contract.listing.ObjectListing
import com.davils.k3.core.contract.listing.VersionListing
import com.davils.k3.core.failure.Failure
import com.davils.k3.core.model.BucketName
import com.davils.kore.core.outcome.Outcome
import com.davils.kore.core.outcome.flatMap
import kotlinx.coroutines.flow.Flow

private const val ENCODING_TYPE: String = "encoding-type"

internal class ObjectListings(private val bucket: BucketName, private val executor: Executor) {
    fun objects(options: ListOptions): Flow<Outcome<ListEntry, Failure>> = Pages.of<ObjectPage, ListEntry, String>(
        fetch = { token -> objectPage(options, token) },
        items = { page -> page.entries },
        next = { page -> page.next },
    )

    fun versions(options: ListOptions): Flow<Outcome<VersionEntry, Failure>> =
        Pages.of<VersionPage, VersionEntry, Pair<String, String?>>(
            fetch = { marker -> versionPage(options, marker) },
            items = { page -> page.entries },
            next = { page -> page.next },
        )

    private suspend fun objectPage(options: ListOptions, token: String?): Outcome<ObjectPage, Failure> {
        val query = common(options) +
            listOfNotNull(
                QueryParameter(name = "list-type", value = "2"),
                options.startAfter?.let { found -> QueryParameter(name = "start-after", value = found) },
                token?.let { found -> QueryParameter(name = "continuation-token", value = found) },
            )
        val request = Request(
            operation = "ListObjectsV2",
            method = Method.Get,
            safety = Safety.ReadOnly,
            bucket = bucket,
            query = query,
        )
        return executor.decoded(request, ObjectListing.serializer()).flatMap(::objectPageOf)
    }

    private suspend fun versionPage(
        options: ListOptions,
        marker: Pair<String, String?>?,
    ): Outcome<VersionPage, Failure> {
        val query = common(options) +
            listOfNotNull(
                QueryParameter("versions"),
                marker?.let { (key, _) -> QueryParameter(name = "key-marker", value = key) },
                marker?.second?.let { version -> QueryParameter(name = "version-id-marker", value = version) },
            )
        val request = Request(
            operation = "ListObjectVersions",
            method = Method.Get,
            safety = Safety.ReadOnly,
            bucket = bucket,
            query = query,
        )
        return executor.decoded(request, VersionListing.serializer()).flatMap(::versionPageOf)
    }

    private fun common(options: ListOptions): List<QueryParameter> = listOfNotNull(
        QueryParameter(name = "max-keys", value = options.pageSize.toString()),
        QueryParameter(name = ENCODING_TYPE, value = ListingKeys.ENCODING),
        options.prefix?.let { found -> QueryParameter(name = "prefix", value = found) },
        options.delimiter?.let { found -> QueryParameter(name = "delimiter", value = found) },
    )

    private fun objectPageOf(listing: ObjectListing): Outcome<ObjectPage, Failure> {
        val encoding = listing.encodingType
        val objects = listing.contents.map { summary -> ListingKeys.summary(summary, encoding)?.let(ListEntry::Object) }
        val prefixes = listing.commonPrefixes.map { prefix ->
            ListingKeys.text(text = prefix.prefix, encodingType = encoding)?.let(ListEntry::Prefix)
        }
        val next = listing.nextContinuationToken?.takeIf { listing.isTruncated == true && it.isNotEmpty() }
        return ListingKeys.all(objects + prefixes).flatMap { entries -> Outcome.Success(ObjectPage(entries, next)) }
    }

    private fun versionPageOf(listing: VersionListing): Outcome<VersionPage, Failure> {
        val encoding = listing.encodingType
        val versions = listing.versions.map { version ->
            val decoded = ListingKeys.version(version, encoding)
            decoded?.let(VersionEntry::Version)
        }
        val markers = listing.deleteMarkers.map { marker ->
            ListingKeys.marker(marker, encoding)?.let(VersionEntry::DeleteMarker)
        }
        val prefixes = listing.commonPrefixes.map { prefix ->
            ListingKeys.text(text = prefix.prefix, encodingType = encoding)?.let(VersionEntry::Prefix)
        }
        val truncatedKey = listing.nextKeyMarker?.takeIf { listing.isTruncated == true }
        val nextKey = truncatedKey?.let { key -> ListingKeys.text(text = key, encodingType = encoding) }
        val next = nextKey?.let { key -> key to listing.nextVersionIdMarker }
        return ListingKeys.all(versions + markers + prefixes).flatMap { entries ->
            Outcome.Success(VersionPage(entries, next))
        }
    }

    private data class ObjectPage(val entries: List<ListEntry>, val next: String?)

    private data class VersionPage(val entries: List<VersionEntry>, val next: Pair<String, String?>?)
}

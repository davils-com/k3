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

import com.davils.k3.client.fixture.bucketName
import com.davils.k3.client.fixture.shouldBeValue
import com.davils.k3.core.checksum.Checksum
import com.davils.k3.core.checksum.ChecksumAlgorithm
import com.davils.k3.core.contract.common.Tag
import com.davils.k3.core.contract.listing.DeleteMarkerEntry
import com.davils.k3.core.contract.listing.ObjectSummary
import com.davils.k3.core.contract.listing.ObjectVersion
import com.davils.k3.core.encryption.Encryption
import com.davils.k3.core.model.ETag
import com.davils.k3.core.model.LegalHoldStatus
import com.davils.k3.core.model.Metadata
import com.davils.k3.core.model.ObjectKey
import com.davils.k3.core.model.PartNumber
import com.davils.k3.core.model.RetentionMode
import com.davils.k3.core.model.StorageClass
import com.davils.k3.core.model.VersionId
import com.davils.kapi.runtime.core.negotiation.MediaType
import com.davils.krypt.core.SecretBytes
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import io.kotest.matchers.string.shouldNotContain
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.io.bytestring.ByteString
import kotlinx.io.bytestring.encodeToByteString
import kotlin.time.Instant

private const val KEY_SIZE: Int = 32

private val key = ObjectKey.parse("k")
private val version = VersionId.parse("v1")
private val tag = ETag.parse("\"e\"")
private val moment = Instant.parse("2026-11-14T10:00:00Z")
private val checksum = Checksum.parseOrNull(ChecksumAlgorithm.Crc32c, "AAAAAA==").shouldNotBeNull()
private val lock = ObjectLock(
    mode = RetentionMode.parse("GOVERNANCE"),
    retainUntil = moment,
    legalHold = LegalHoldStatus.parse("ON"),
)
private val secretMetadata = Metadata.of(mapOf("secret" to "hidden-value"))
private val chunks: () -> Flow<ByteString> = { emptyFlow() }

private fun head(size: Long = 1): ObjectHead = ObjectHead(
    key = key,
    size = size,
    eTag = tag,
    lastModified = moment,
    mediaType = MediaType.OctetStream,
    metadata = secretMetadata,
    versionId = version,
    storageClass = StorageClass.Standard,
    checksums = listOf(checksum),
    parts = 2,
    lock = lock,
    tagCount = 1,
)

private fun bareHead(): ObjectHead = ObjectHead(
    key = key,
    size = 0,
    eTag = null,
    lastModified = null,
    mediaType = null,
    metadata = Metadata.None,
    versionId = null,
    storageClass = null,
    checksums = emptyList(),
    parts = null,
    lock = null,
    tagCount = null,
)

class ValuesTest : FunSpec({
    context("results") {
        test("compare by value and keep metadata and content out of their description") {
            shouldBeValue({ head() }, bareHead())
            shouldBeValue({ bareHead() }, head())
            head().toString() shouldNotContain "hidden-value"
            shouldBeValue({ StoredObject(head(), "x".encodeToByteString()) }, StoredObject(head(), ByteString()))
            StoredObject(head(), "secret body".encodeToByteString()).toString() shouldNotContain "secret body"
            shouldBeValue({ PutResult(tag, version, checksum) }, PutResult(null, null, null))
            shouldBeValue({ PutResult(null, null, null) }, PutResult(tag, version, checksum))
            shouldBeValue({ Deletion(version, isDeleteMarker = true) }, Deletion(null, isDeleteMarker = false))
            shouldBeValue({ Deletion(null, isDeleteMarker = false) }, Deletion(version, isDeleteMarker = true))
        }

        test("of listings compare by value") {
            val summary = ObjectSummary(key = key, lastModified = moment, size = 1)
            val objectVersion = ObjectVersion(key = key, versionId = version, isLatest = true, lastModified = moment)
            val marker = DeleteMarkerEntry(key = key, versionId = version, isLatest = true, lastModified = moment)
            shouldBeValue({ ListEntry.Object(summary) }, ListEntry.Prefix("p"))
            shouldBeValue({ ListEntry.Prefix("p") }, ListEntry.Prefix("q"))
            shouldBeValue({ VersionEntry.Version(objectVersion) }, VersionEntry.Prefix("p"))
            shouldBeValue({ VersionEntry.DeleteMarker(marker) }, VersionEntry.Prefix("p"))
            shouldBeValue({ VersionEntry.Prefix("p") }, VersionEntry.Prefix("q"))
        }
    }

    context("options") {
        test("compare by value with and without their optional parts") {
            val full = Conditions(
                ifMatch = tag,
                ifNoneMatch = tag,
                ifModifiedSince = moment,
                ifUnmodifiedSince = moment,
            )
            shouldBeValue({ full }, Conditions.None)
            shouldBeValue({ Conditions.None }, full)
            shouldBeValue({ lock }, ObjectLock())
            shouldBeValue({ ObjectLock() }, lock)
            shouldBeValue(
                {
                    PutOptions(
                        tags = listOf(Tag(key = "a", value = "b")),
                        storageClass = StorageClass.Glacier,
                        lock = lock,
                    )
                },
                PutOptions(),
            )
            shouldBeValue({ PutOptions() }, PutOptions(isCreateOnly = true))
            shouldBeValue(
                { GetOptions(versionId = version, partNumber = PartNumber.First, conditions = full) },
                GetOptions(range = 0L..1L),
            )
            shouldBeValue({ GetOptions() }, GetOptions(isChecksumVerified = false))
            shouldBeValue(
                { DeleteOptions(versionId = version, ifMatch = tag, isGovernanceBypassed = true) },
                DeleteOptions(),
            )
            shouldBeValue({ DeleteOptions() }, DeleteOptions(versionId = version))
            shouldBeValue(
                {
                    CopyOptions(
                        metadata = secretMetadata,
                        tags = listOf(Tag(key = "a", value = "b")),
                        storageClass = StorageClass.Standard,
                    )
                },
                CopyOptions(),
            )
            shouldBeValue({ CopyOptions() }, CopyOptions(checksum = ChecksumAlgorithm.Sha1))
            shouldBeValue({ CopySource(bucketName, key, version) }, CopySource(bucketName, key))
            shouldBeValue({ CopySource(bucketName, key) }, CopySource(bucketName, key, version))
            shouldBeValue({ ListOptions(prefix = "a", delimiter = "/") }, ListOptions())
            shouldBeValue({ ListOptions() }, ListOptions(pageSize = 1))
        }

        test("hide the key of the customer") {
            val secret = SecretBytes.copyOf(ByteArray(KEY_SIZE))
            val customer = Encryption.CustomerKey.ofOrNull(secret).shouldNotBeNull()
            GetOptions(customerKey = customer).toString() shouldNotContain customer.keyMd5
            CopySource(bucketName, key, customerKey = customer).toString() shouldContain "photos"
        }
    }

    context("bodies") {
        test("compare by value and by their source of chunks") {
            val bytes = "x".encodeToByteString()
            shouldBeValue({ Body.Bytes(bytes, MediaType.OctetStream) }, Body.Bytes(bytes))
            shouldBeValue(
                { Body.Stream(length = 1, mediaType = null, chunks = chunks) },
                Body.Stream(length = 2, chunks = chunks),
            )
            Body.Bytes(bytes).length shouldBe 1
        }
    }
})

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

package com.davils.k3.transfer

import com.davils.k3.client.objects.Conditions
import com.davils.k3.client.objects.CopySource
import com.davils.k3.client.uploads.UploadOptions
import com.davils.k3.core.failure.Failure
import com.davils.k3.core.model.ETag
import com.davils.k3.core.model.Metadata
import com.davils.k3.core.model.ObjectKey
import com.davils.k3.core.model.VersionId
import com.davils.k3.transfer.fixture.ABORT
import com.davils.k3.transfer.fixture.FakeSession
import com.davils.k3.transfer.fixture.FakeStore
import com.davils.k3.transfer.fixture.SMALL
import com.davils.k3.transfer.fixture.Stored
import com.davils.k3.transfer.fixture.TAG
import com.davils.k3.transfer.fixture.THREE_PARTS
import com.davils.k3.transfer.fixture.VERSION
import com.davils.k3.transfer.fixture.broken
import com.davils.k3.transfer.fixture.bucket
import com.davils.k3.transfer.fixture.bytesOf
import com.davils.k3.transfer.fixture.fails
import com.davils.k3.transfer.fixture.key
import com.davils.k3.transfer.fixture.parted
import com.davils.k3.transfer.fixture.succeeds
import com.davils.k3.transfer.fixture.transferOf
import com.davils.kapi.runtime.core.negotiation.MediaType
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldContain
import io.kotest.matchers.shouldBe

private val copyKey: ObjectKey = ObjectKey.parse("copy.bin")
private val sourceMetadata: Metadata = Metadata.of(mapOf("origin" to "source"))
private val png: MediaType = MediaType.parse("image/png")
private val source: CopySource = CopySource(bucket, key)

private fun FakeStore.source(size: Int) {
    objects[key.value] = Stored(
        bytes = bytesOf(size),
        checksums = listOf(FakeStore.full(bytesOf(size))),
        metadata = sourceMetadata,
        mediaType = png,
    )
}

private fun FakeSession.copiedVersions(): Set<VersionId?> = copied.mapTo(mutableSetOf()) { found -> found.versionId }

private fun FakeSession.copiedConditions(): Set<Conditions> = copied.mapTo(mutableSetOf()) { found -> found.conditions }

class CopyTest : FunSpec({
    test("copy a small object in one request") {
        val store = FakeStore()
        store.source(SMALL)

        val transfer = transferOf(store, this)

        transfer.copy(source, bucket, copyKey).succeeds()

        store.calls shouldBe listOf("head", "copy")
        store.bytesAt(copyKey) shouldBe bytesOf(SMALL)
    }

    test("copy a large object in parts pinned to its version and entity tag, carrying its metadata") {
        val store = FakeStore()
        store.source(THREE_PARTS)
        val transfer = transferOf(store, this) { parted() }

        transfer.copy(source, bucket, copyKey).succeeds()

        val session = store.sessions.single()
        session.copiedVersions() shouldBe setOf(VERSION)
        session.copiedConditions() shouldBe setOf(Conditions(ifMatch = TAG))
        session.target.options.metadata shouldBe sourceMetadata
        session.target.options.mediaType shouldBe png
        store.bytesAt(copyKey) shouldBe bytesOf(THREE_PARTS)
    }

    test("keep the version a caller names") {
        val store = FakeStore()
        store.source(THREE_PARTS)
        val version = VersionId.parse("mine")
        val transfer = transferOf(store, this) { parted() }

        transfer.copy(CopySource(bucket, key, versionId = version), bucket, copyKey).succeeds()

        store.sessions.single().copiedVersions() shouldBe setOf(version)
    }

    test("keep the conditions and options a caller names") {
        val store = FakeStore()
        store.source(THREE_PARTS)
        val conditions = Conditions(ifMatch = ETag.parse(""""mine""""))
        val options = UploadOptions(
            metadata = Metadata.of(mapOf("a" to "b")),
            mediaType = MediaType.parse("text/plain"),
        )
        val transfer = transferOf(store, this) { parted() }
        val conditional = CopySource(bucket, key, conditions = conditions)

        transfer.copy(source = conditional, bucket = bucket, key = copyKey, options = options).succeeds()

        val session = store.sessions.single()
        session.copiedConditions() shouldBe setOf(conditions)
        session.target.options.metadata shouldBe options.metadata
        session.target.options.mediaType shouldBe options.mediaType
    }

    test("abort a copy whose part fails and fail when the source has no head") {
        val store = FakeStore()
        store.source(THREE_PARTS)
        store.failures["copyPart"] = broken
        val transfer = transferOf(store, this) { parted() }

        transfer.copy(source, bucket, copyKey).fails<Failure.Refused>()
        store.calls shouldContain ABORT
        transfer.copy(CopySource(bucket, copyKey), bucket, key).fails<Failure.Refused>()
        store.failures["copy"] = Failure.Refused("no")
        store.source(SMALL)
        transfer.copy(source, bucket, copyKey).fails<Failure.Refused>()
    }
})

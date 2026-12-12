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

import com.davils.k3.client.internal.execution.Answer
import com.davils.k3.client.objects.ObjectHead
import com.davils.k3.client.objects.ObjectLock
import com.davils.k3.core.checksum.Checksum
import com.davils.k3.core.checksum.ChecksumAlgorithm
import com.davils.k3.core.model.ETag
import com.davils.k3.core.model.LegalHoldStatus
import com.davils.k3.core.model.Metadata
import com.davils.k3.core.model.ObjectKey
import com.davils.k3.core.model.RetentionMode
import com.davils.k3.core.model.StorageClass
import com.davils.k3.core.model.VersionId
import com.davils.kapi.runtime.core.conditional.HttpDate
import com.davils.kapi.runtime.core.negotiation.MediaType
import com.davils.kore.core.failure.isolated
import kotlin.time.Instant

private const val RANGE_SEPARATOR: Char = '/'

internal object HeadReader {
    fun of(key: ObjectKey, answer: Answer): ObjectHead = ObjectHead(
        key = key,
        size = sizeOf(answer),
        eTag = answer.header("etag")?.let(ETag::parseOrNull),
        lastModified = answer.header("last-modified")?.let(::dateOf),
        mediaType = answer.header("content-type")?.let(MediaType::parseOrNull),
        metadata = metadataOf(answer),
        versionId = versionOf(answer),
        storageClass = answer.header("x-amz-storage-class")?.let(StorageClass::parseOrNull),
        checksums = checksumsOf(answer),
        parts = answer.header("x-amz-mp-parts-count")?.toIntOrNull(),
        lock = lockOf(answer),
        tagCount = answer.header("x-amz-tagging-count")?.toIntOrNull(),
    )

    fun versionOf(answer: Answer): VersionId? = answer.header("x-amz-version-id")?.let(VersionId::parseOrNull)

    fun checksumsOf(answer: Answer): List<Checksum> = ChecksumAlgorithm.entries.mapNotNull { algorithm ->
        answer.header(algorithm.header)?.let { value -> Checksum.parseOrNull(algorithm, value) }
    }

    private fun sizeOf(answer: Answer): Long {
        val range = answer.header("content-range")
        val tail = range?.substringAfterLast(RANGE_SEPARATOR)
        val total = tail?.toLongOrNull()
        return total ?: answer.header("content-length")?.toLongOrNull() ?: 0
    }

    private fun metadataOf(answer: Answer): Metadata {
        val names = answer.headers.names.filter { name -> name.startsWith(Headers.METADATA) }
        val entries = names.associate { name -> name.removePrefix(Headers.METADATA) to answer.header(name).orEmpty() }
        return Metadata.ofOrNull(entries) ?: Metadata.None
    }

    private fun dateOf(text: String): Instant? =
        HttpDate.parseOrNull(text)?.let { date -> Instant.fromEpochSeconds(date.epochSeconds) }

    private fun instantOf(text: String): Instant? = isolated { Instant.parse(text) }.getOrNull()

    private fun lockOf(answer: Answer): ObjectLock? {
        val mode = answer.header("x-amz-object-lock-mode")?.let(RetentionMode::parseOrNull)
        val until = answer.header("x-amz-object-lock-retain-until-date")?.let(::instantOf)
        val hold = answer.header("x-amz-object-lock-legal-hold")?.let(LegalHoldStatus::parseOrNull)
        val lock = ObjectLock(mode = mode, retainUntil = until, legalHold = hold)
        return lock.takeUnless { mode == null && until == null && hold == null }
    }
}

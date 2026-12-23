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

package com.davils.k3.transfer.fixture

import com.davils.k3.client.objects.CopySource
import com.davils.k3.client.objects.PutResult
import com.davils.k3.client.uploads.UploadedPart
import com.davils.k3.core.checksum.ChecksumAlgorithm
import com.davils.k3.core.checksum.checksum
import com.davils.k3.core.checksum.compositeChecksum
import com.davils.k3.core.contract.multipart.PartSummary
import com.davils.k3.core.failure.Failure
import com.davils.k3.core.model.PartNumber
import com.davils.k3.core.model.UploadId
import com.davils.k3.transfer.internal.store.UploadSession
import com.davils.k3.transfer.internal.store.UploadTarget
import com.davils.kore.core.outcome.Outcome
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.asFlow
import kotlinx.io.Buffer
import kotlinx.io.bytestring.ByteString
import kotlinx.io.readByteString
import kotlinx.io.write
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CopyOnWriteArrayList

internal class FakeSession(
    private val store: FakeStore,
    val target: UploadTarget,
    override val uploadId: UploadId,
    private val listed: List<Outcome<PartSummary, Failure>> = emptyList(),
) : UploadSession {
    val uploaded: MutableMap<Int, ByteString> = store.uploadedParts.getOrPut(uploadId) { ConcurrentHashMap() }
    val copied: MutableList<CopySource> = CopyOnWriteArrayList()
    var completed: List<UploadedPart>? = null

    override val checksum: ChecksumAlgorithm get() = target.options.checksum

    override suspend fun upload(number: PartNumber, bytes: ByteString): Outcome<UploadedPart, Failure> {
        store.calls += "upload"
        store.beforeUpload(number.value)
        val failure = store.failures["upload"] ?: store.failures["upload:${number.value}"]
        failure?.let { found -> return Outcome.Failure(found) }
        uploaded[number.value] = bytes
        return Outcome.Success(UploadedPart(number, TAG, checksum.checksum(bytes)))
    }

    override suspend fun copy(
        number: PartNumber,
        source: CopySource,
        range: LongRange,
    ): Outcome<UploadedPart, Failure> {
        store.calls += "copyPart"
        store.failures["copyPart"]?.let { found -> return Outcome.Failure(found) }
        copied += source
        val bytes = store.objects.getValue(source.key.value).bytes
        uploaded[number.value] = bytes.substring(startIndex = range.first.toInt(), endIndex = (range.last + 1).toInt())
        return Outcome.Success(UploadedPart(number, TAG, null))
    }

    override suspend fun complete(parts: List<UploadedPart>): Outcome<PutResult, Failure> {
        store.calls += "complete"
        store.failures["complete"]?.let { found -> return Outcome.Failure(found) }
        completed = parts
        val ordered = parts.sortedBy { part -> part.number }.map { part -> uploaded.getValue(part.number.value) }
        val joined = Buffer().use { buffer ->
            ordered.forEach { bytes -> buffer.write(bytes) }
            buffer.readByteString()
        }
        val partChecksums = ordered.map { bytes -> checksum.checksum(bytes) }
        store.objects[target.key.value] = Stored(
            bytes = joined,
            checksums = listOf(compositeChecksum(checksum, partChecksums)),
            metadata = target.options.metadata,
            mediaType = target.options.mediaType,
            parts = ordered.withIndex().associate { (index, bytes) -> index + 1 to bytes },
        )
        return Outcome.Success(PutResult(eTag = TAG, versionId = null, checksum = null))
    }

    override suspend fun abort(): Outcome<Unit, Failure> {
        store.calls += "abort"
        store.beforeAbort()
        store.failures["abort"]?.let { found -> return Outcome.Failure(found) }
        return Outcome.Success(Unit)
    }

    override fun parts(): Flow<Outcome<PartSummary, Failure>> = listed.asFlow()
}

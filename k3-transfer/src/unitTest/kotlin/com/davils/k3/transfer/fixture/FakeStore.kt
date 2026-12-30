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
import com.davils.k3.client.objects.ListEntry
import com.davils.k3.client.objects.ObjectHead
import com.davils.k3.client.objects.PutResult
import com.davils.k3.core.checksum.Checksum
import com.davils.k3.core.checksum.ChecksumAlgorithm
import com.davils.k3.core.checksum.checksum
import com.davils.k3.core.contract.listing.ObjectSummary
import com.davils.k3.core.contract.multipart.PartSummary
import com.davils.k3.core.encryption.Encryption
import com.davils.k3.core.failure.Failure
import com.davils.k3.core.model.BucketName
import com.davils.k3.core.model.ETag
import com.davils.k3.core.model.ObjectKey
import com.davils.k3.core.model.UploadId
import com.davils.k3.core.model.VersionId
import com.davils.k3.transfer.internal.store.FetchedPiece
import com.davils.k3.transfer.internal.store.Piece
import com.davils.k3.transfer.internal.store.PieceRequest
import com.davils.k3.transfer.internal.store.TransferStore
import com.davils.k3.transfer.internal.store.UploadSession
import com.davils.k3.transfer.internal.store.UploadTarget
import com.davils.kore.core.outcome.Outcome
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.asFlow
import kotlinx.io.bytestring.ByteString
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CopyOnWriteArrayList
import kotlin.time.Instant

internal val TAG: ETag = ETag.parse("\"tag\"")
internal val VERSION: VersionId = VersionId.parse("v-1")

internal class FakeStore : TransferStore {
    val objects: MutableMap<String, Stored> = ConcurrentHashMap()
    val calls: MutableList<String> = CopyOnWriteArrayList()
    val reads: MutableList<PieceRequest> = CopyOnWriteArrayList()
    val failures: MutableMap<String, Failure> = ConcurrentHashMap()
    val sessions: MutableList<FakeSession> = CopyOnWriteArrayList()
    val uploadedParts: MutableMap<UploadId, MutableMap<Int, ByteString>> = ConcurrentHashMap()
    val extraEntries: MutableList<Outcome<ListEntry, Failure>> = CopyOnWriteArrayList()
    var listedParts: List<Outcome<PartSummary, Failure>> = emptyList()
    var afterStart: suspend () -> Unit = {}
    var beforeUpload: suspend (Int) -> Unit = {}
    var beforeAbort: suspend () -> Unit = {}
    var heads: (ObjectHead) -> ObjectHead = { head -> head }
    var pieces: (PieceRequest, FetchedPiece) -> FetchedPiece = { _, piece -> piece }

    fun stored(key: String): Stored? = objects[key]

    fun bytesAt(key: ObjectKey): ByteString? = objects[key.value]?.bytes

    fun count(call: String): Int = calls.count { found -> found == call }

    fun store(key: String, bytes: ByteString, checksums: List<Checksum> = listOf(full(bytes))) {
        objects[key] = Stored(bytes = bytes, checksums = checksums)
    }

    override suspend fun head(
        bucket: BucketName,
        key: ObjectKey,
        versionId: VersionId?,
        customerKey: Encryption.CustomerKey?,
    ): Outcome<ObjectHead, Failure> {
        calls += "head"
        val stored = objects[key.value]
        val failure = failures["head"]
        if (failure != null || stored == null) return Outcome.Failure(failure ?: Failure.Refused("missing"))
        val head = ObjectHead(
            key = key,
            size = stored.bytes.size.toLong(),
            eTag = TAG,
            lastModified = null,
            mediaType = stored.mediaType,
            metadata = stored.metadata,
            versionId = VERSION,
            storageClass = null,
            checksums = stored.checksums,
            parts = null,
            lock = null,
            tagCount = null,
        )
        return Outcome.Success(heads(head))
    }

    override suspend fun read(request: PieceRequest): Outcome<FetchedPiece, Failure> {
        reads += request
        failures["read"]?.let { failure -> return Outcome.Failure(failure) }
        val stored = objects.getValue(request.key.value)
        val fetched = when (val piece = request.piece) {
            is Piece.Range -> {
                val start = piece.range.first.toInt()
                val end = (piece.range.last + 1).toInt()
                FetchedPiece(
                    checksums = emptyList(),
                    content = stored.bytes.substring(startIndex = start, endIndex = end),
                )
            }

            is Piece.Part -> {
                val part = stored.parts.getValue(piece.number.value)
                FetchedPiece(checksums = listOf(full(part)), content = part)
            }
        }
        return Outcome.Success(pieces(request, fetched))
    }

    override suspend fun put(target: UploadTarget, bytes: ByteString): Outcome<PutResult, Failure> {
        calls += "put"
        failures["put"]?.let { failure -> return Outcome.Failure(failure) }
        objects[target.key.value] = Stored(
            bytes = bytes,
            checksums = listOf(full(bytes)),
            metadata = target.options.metadata,
            mediaType = target.options.mediaType,
        )
        return Outcome.Success(PutResult(eTag = TAG, versionId = null, checksum = full(bytes)))
    }

    override suspend fun copy(target: UploadTarget, source: CopySource): Outcome<PutResult, Failure> {
        calls += "copy"
        failures["copy"]?.let { failure -> return Outcome.Failure(failure) }
        objects[target.key.value] = objects.getValue(source.key.value)
        return Outcome.Success(PutResult(eTag = TAG, versionId = null, checksum = null))
    }

    override suspend fun start(target: UploadTarget): Outcome<UploadSession, Failure> {
        calls += "start"
        failures["start"]?.let { failure -> return Outcome.Failure(failure) }
        val session = FakeSession(this, target, UploadId.parse("u-${sessions.size + 1}"))
        sessions += session
        afterStart()
        return Outcome.Success(session)
    }

    override fun resume(target: UploadTarget, uploadId: UploadId): UploadSession {
        calls += "resume"
        val session = FakeSession(store = this, target = target, uploadId = uploadId, listed = listedParts)
        sessions += session
        return session
    }

    override fun list(bucket: BucketName, prefix: String): Flow<Outcome<ListEntry, Failure>> {
        calls += "list"
        val matching = objects.entries.filter { (key, _) -> key.startsWith(prefix) }.sortedBy { (key, _) -> key }
        val entries = matching.map { (key, stored) ->
            val summary = ObjectSummary(
                key = ObjectKey.parse(key),
                lastModified = Instant.fromEpochSeconds(0),
                size = stored.bytes.size.toLong(),
            )
            Outcome.Success(ListEntry.Object(summary))
        }
        val failure = failures["list"]?.let { found -> listOf(Outcome.Failure(found)) }.orEmpty()
        return (entries + extraEntries + failure).asFlow()
    }

    companion object {
        fun full(bytes: ByteString): Checksum = ChecksumAlgorithm.Crc32c.checksum(bytes)
    }
}

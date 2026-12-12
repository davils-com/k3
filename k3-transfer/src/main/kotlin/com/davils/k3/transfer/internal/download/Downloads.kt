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

package com.davils.k3.transfer.internal.download

import com.davils.k3.client.objects.ObjectHead
import com.davils.k3.core.Limits
import com.davils.k3.core.checksum.checksum
import com.davils.k3.core.failure.Failure
import com.davils.k3.core.model.PartNumber
import com.davils.k3.transfer.TransferBuilder
import com.davils.k3.transfer.TransferConfiguration
import com.davils.k3.transfer.TransferTarget
import com.davils.k3.transfer.internal.engine.Fault
import com.davils.k3.transfer.internal.engine.Parallel
import com.davils.k3.transfer.internal.engine.PartGuard
import com.davils.k3.transfer.internal.engine.PartPlan
import com.davils.k3.transfer.internal.engine.ProgressTracker
import com.davils.k3.transfer.internal.engine.length
import com.davils.k3.transfer.internal.engine.orFault
import com.davils.k3.transfer.internal.store.Piece
import com.davils.k3.transfer.internal.store.PieceRequest
import com.davils.k3.transfer.internal.store.TransferStore
import kotlinx.coroutines.flow.Flow
import kotlinx.io.bytestring.ByteString

private const val SHORT: String = "a range arrived with another size than requested"

internal class Downloads(
    private val store: TransferStore,
    private val configuration: TransferConfiguration,
    private val guard: PartGuard,
) {
    suspend fun download(source: DownloadSource, target: TransferTarget, tracker: ProgressTracker): ObjectHead {
        val found = store.head(
            bucket = source.bucket,
            key = source.key,
            versionId = source.versionId,
            customerKey = source.customerKey,
        )
        val head = found.orFault()
        val pieces = piecesOf(head)
        tracker.planned(head.size, pieces.size)
        val fetched = Parallel.ordered(count = pieces.size, concurrency = configuration.concurrency) { index ->
            fetched(requestOf(source, head, pieces[index]), tracker)
        }
        written(target, Verified.of(fetched, head))
        return head
    }

    private fun piecesOf(head: ObjectHead): List<Piece> {
        val parts = head.checksums.firstNotNullOfOrNull { checksum -> checksum.parts }
        val partwise = parts?.takeIf { count -> isPartwise(head.size, count) }
        if (partwise != null) return List(partwise) { index -> Piece.Part(PartNumber.of(index + 1)) }
        val plan = PartPlan(size = head.size, partSize = configuration.partSize)
        return List(plan.count) { index -> Piece.Range(plan.rangeOf(index)) }
    }

    private fun isPartwise(size: Long, parts: Int): Boolean =
        parts in Limits.FIRST_PART_NUMBER..Limits.LAST_PART_NUMBER && size <= parts * TransferBuilder.MAXIMUM_PART_SIZE

    private fun requestOf(source: DownloadSource, head: ObjectHead, piece: Piece): PieceRequest {
        val range = (piece as? Piece.Range)?.range
        val limit = range?.length ?: TransferBuilder.MAXIMUM_PART_SIZE
        return PieceRequest(
            bucket = source.bucket,
            key = source.key,
            piece = piece,
            versionId = head.versionId ?: source.versionId,
            eTag = head.eTag,
            customerKey = source.customerKey,
            limit = limit,
        )
    }

    private suspend fun fetched(request: PieceRequest, tracker: ProgressTracker): ByteString {
        val content = guard.verified { checked(request) }
        tracker.advanced(content.size.toLong())
        return content
    }

    private suspend fun checked(request: PieceRequest): ByteString {
        val read = store.read(request).orFault()
        val piece = request.piece
        if (piece is Piece.Range && read.content.size.toLong() != piece.range.length) {
            throw Fault(Failure.Malformed(SHORT), isCorrupted = true)
        }
        if (piece is Piece.Part) {
            val expected = read.checksums.filter { checksum -> checksum.isFullObject }
            expected.forEach { checksum ->
                Verified.verify(expected = checksum, actual = checksum.algorithm.checksum(read.content))
            }
        }
        return read.content
    }

    private suspend fun written(target: TransferTarget, chunks: Flow<ByteString>) {
        when (target) {
            is TransferTarget.Sink -> chunks.collect { chunk -> target.consume(chunk) }
            is TransferTarget.File -> FileWrites.written(target.fileSystem, target.path, chunks)
        }
    }
}

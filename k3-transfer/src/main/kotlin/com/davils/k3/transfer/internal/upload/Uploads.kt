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

package com.davils.k3.transfer.internal.upload

import com.davils.k3.client.objects.PutResult
import com.davils.k3.client.uploads.UploadedPart
import com.davils.k3.core.checksum.checksum
import com.davils.k3.core.failure.Failure
import com.davils.k3.core.model.PartNumber
import com.davils.k3.transfer.TransferBuilder
import com.davils.k3.transfer.TransferConfiguration
import com.davils.k3.transfer.TransferSource
import com.davils.k3.transfer.internal.engine.Fault
import com.davils.k3.transfer.internal.engine.Parallel
import com.davils.k3.transfer.internal.engine.PartGuard
import com.davils.k3.transfer.internal.engine.PartPlan
import com.davils.k3.transfer.internal.engine.ProgressTracker
import com.davils.k3.transfer.internal.engine.TransferLog
import com.davils.k3.transfer.internal.engine.aborted
import com.davils.k3.transfer.internal.engine.orFault
import com.davils.k3.transfer.internal.store.ChecksumFields
import com.davils.k3.transfer.internal.store.TransferStore
import com.davils.k3.transfer.internal.store.UploadSession
import com.davils.k3.transfer.internal.store.UploadTarget
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.channels.ReceiveChannel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.buffer
import kotlinx.coroutines.flow.produceIn
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.withContext
import kotlinx.io.bytestring.ByteString

private const val UPLOAD: String = "upload"
private const val TOO_LARGE: String = "the object needs parts larger than a transfer holds in memory"
private const val TOO_MANY_PARTS: String = "the stream needs more than 10000 parts"

internal class Uploads(
    private val store: TransferStore,
    private val configuration: TransferConfiguration,
    private val log: TransferLog,
    private val guard: PartGuard,
) {
    private val multipart = Multipart(store, configuration, log)

    suspend fun upload(target: UploadTarget, source: TransferSource, tracker: ProgressTracker): PutResult =
        when (source) {
            is TransferSource.Bytes -> sized(target, BytesSource(source.bytes), tracker)
            is TransferSource.File -> sized(target, FileSource(source.fileSystem, source.path), tracker)
            is TransferSource.Chunks -> streamed(target, source.chunks, tracker)
        }

    private suspend fun sized(target: UploadTarget, source: SizedSource, tracker: ProgressTracker): PutResult {
        val size = source.size()
        if (size <= configuration.multipartThreshold) return single(target, source.read(0L until size), tracker)
        val plan = PartPlan.of(size, configuration.partSize)
        if (plan.partSize > TransferBuilder.MAXIMUM_PART_SIZE) throw Fault(Failure.Refused(TOO_LARGE))
        tracker.planned(size, plan.count)
        val run = multipart.open(target, plan)
        return finished(target, run) {
            Parallel.all(count = plan.count, concurrency = configuration.concurrency) { index ->
                val bytes = source.read(plan.rangeOf(index))
                resumedOrNull(run, index + 1, bytes)?.also { tracker.advanced(bytes.size.toLong()) }
                    ?: part(upload = run.session, number = index + 1, bytes = bytes, tracker = tracker)
            }
        }
    }

    private fun resumedOrNull(run: MultipartRun, number: Int, bytes: ByteString): UploadedPart? {
        val listed = run.done[number]?.takeIf { summary -> summary.size == bytes.size.toLong() } ?: return null
        val algorithm = run.session.checksum
        val checksum = algorithm.checksum(bytes)
        val isSame = ChecksumFields.of(listed, algorithm)?.value == checksum.value
        return UploadedPart(PartNumber.of(number), listed.eTag, checksum).takeIf { isSame }
    }

    private suspend fun streamed(target: UploadTarget, chunks: Flow<ByteString>, tracker: ProgressTracker): PutResult =
        coroutineScope {
            val rechunked = Rechunk.of(chunks, configuration.partSize)
            val parts = rechunked.buffer(Channel.RENDEZVOUS).produceIn(this)
            val first = parts.nextOrNull() ?: ByteString()
            val second = parts.nextOrNull()
            streamedOf(target = target, first = first, second = second, rest = parts, tracker = tracker)
        }

    private suspend fun streamedOf(
        target: UploadTarget,
        first: ByteString,
        second: ByteString?,
        rest: ReceiveChannel<ByteString>,
        tracker: ProgressTracker,
    ): PutResult {
        if (second == null) return single(target, first, tracker)
        val run = multipart.open(target, plan = null)
        return finished(target, run) {
            streamedParts(upload = run.session, head = listOf(first, second), rest = rest, tracker = tracker)
        }
    }

    private suspend fun streamedParts(
        upload: UploadSession,
        head: List<ByteString>,
        rest: ReceiveChannel<ByteString>,
        tracker: ProgressTracker,
    ): List<UploadedPart> = coroutineScope {
        val permits = Semaphore(configuration.concurrency)
        val started = mutableListOf<Deferred<UploadedPart>>()
        val launch: suspend (ByteString) -> Unit = { bytes ->
            val number = started.size + 1
            if (PartNumber.ofOrNull(number) == null) throw Fault(Failure.Refused(TOO_MANY_PARTS))
            permits.acquire()
            started += async {
                try {
                    part(upload = upload, number = number, bytes = bytes, tracker = tracker)
                } finally {
                    permits.release()
                }
            }
        }
        head.forEach { bytes -> launch(bytes) }
        for (bytes in rest) launch(bytes)
        started.awaitAll()
    }

    private suspend fun single(target: UploadTarget, bytes: ByteString, tracker: ProgressTracker): PutResult {
        tracker.planned(bytes.size.toLong(), 1)
        val result = guard.verified { store.put(target, bytes).orFault() }
        tracker.advanced(bytes.size.toLong())
        return result
    }

    private suspend fun part(
        upload: UploadSession,
        number: Int,
        bytes: ByteString,
        tracker: ProgressTracker,
    ): UploadedPart {
        val uploaded = guard.verified { upload.upload(PartNumber.of(number), bytes).orFault() }
        tracker.advanced(bytes.size.toLong())
        return uploaded
    }

    private suspend fun finished(
        target: UploadTarget,
        run: MultipartRun,
        parts: suspend () -> List<UploadedPart>,
    ): PutResult {
        var isFinished = false
        try {
            val result = run.session.complete(parts()).orFault()
            run.checkpoints?.remove(target.bucket, target.key)
            isFinished = true
            return result
        } finally {
            withContext(NonCancellable) { released(run, isFinished) }
        }
    }

    private suspend fun released(run: MultipartRun, isFinished: Boolean) {
        if (isFinished || run.checkpoints != null) return
        run.session.aborted(UPLOAD, log)
    }

    private suspend fun ReceiveChannel<ByteString>.nextOrNull(): ByteString? {
        val received = receiveCatching()
        received.exceptionOrNull()?.let { cause -> throw cause }
        return received.getOrNull()
    }
}

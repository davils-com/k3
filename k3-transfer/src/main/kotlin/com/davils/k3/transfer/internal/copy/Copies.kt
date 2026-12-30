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

package com.davils.k3.transfer.internal.copy

import com.davils.k3.client.objects.Conditions
import com.davils.k3.client.objects.CopySource
import com.davils.k3.client.objects.ObjectHead
import com.davils.k3.client.objects.PutResult
import com.davils.k3.client.uploads.UploadOptions
import com.davils.k3.client.uploads.UploadedPart
import com.davils.k3.core.model.Metadata
import com.davils.k3.core.model.PartNumber
import com.davils.k3.transfer.TransferConfiguration
import com.davils.k3.transfer.internal.engine.Parallel
import com.davils.k3.transfer.internal.engine.PartGuard
import com.davils.k3.transfer.internal.engine.PartPlan
import com.davils.k3.transfer.internal.engine.ProgressTracker
import com.davils.k3.transfer.internal.engine.TransferLog
import com.davils.k3.transfer.internal.engine.aborted
import com.davils.k3.transfer.internal.engine.length
import com.davils.k3.transfer.internal.engine.orFault
import com.davils.k3.transfer.internal.engine.started
import com.davils.k3.transfer.internal.store.TransferStore
import com.davils.k3.transfer.internal.store.UploadSession
import com.davils.k3.transfer.internal.store.UploadTarget
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext

private const val COPY: String = "copy"

internal class Copies(
    private val store: TransferStore,
    private val configuration: TransferConfiguration,
    private val log: TransferLog,
    private val guard: PartGuard,
) {
    suspend fun copy(source: CopySource, target: UploadTarget, tracker: ProgressTracker): PutResult {
        val found = store.head(
            bucket = source.bucket,
            key = source.key,
            versionId = source.versionId,
            customerKey = source.customerKey,
        )
        val head = found.orFault()
        if (head.size <= configuration.multipartThreshold) {
            return single(source = source, target = target, size = head.size, tracker = tracker)
        }
        val plan = PartPlan.of(size = head.size, preferred = configuration.partSize)
        tracker.planned(head.size, plan.count)
        val session = store.started(carried(target, head))
        return finished(session) {
            parts(session = session, source = pinned(source, head), plan = plan, tracker = tracker)
        }
    }

    private fun carried(target: UploadTarget, head: ObjectHead): UploadTarget {
        val options = target.options
        val metadata = options.metadata.takeUnless { found -> found == Metadata.None } ?: head.metadata
        val carried = UploadOptions(
            metadata = metadata,
            tags = options.tags,
            storageClass = options.storageClass,
            encryption = options.encryption,
            checksum = options.checksum,
            cacheControl = options.cacheControl,
            contentDisposition = options.contentDisposition,
            contentEncoding = options.contentEncoding,
            contentLanguage = options.contentLanguage,
            lock = options.lock,
            mediaType = options.mediaType ?: head.mediaType,
        )
        return target.copy(options = carried)
    }

    private fun pinned(source: CopySource, head: ObjectHead): CopySource {
        val conditions = source.conditions.takeUnless { found -> found == Conditions.None }
        return CopySource(
            bucket = source.bucket,
            key = source.key,
            versionId = source.versionId ?: head.versionId,
            conditions = conditions ?: Conditions(ifMatch = head.eTag),
            customerKey = source.customerKey,
        )
    }

    private suspend fun parts(
        session: UploadSession,
        source: CopySource,
        plan: PartPlan,
        tracker: ProgressTracker,
    ): List<UploadedPart> = Parallel.all(count = plan.count, concurrency = configuration.concurrency) { index ->
        val range = plan.rangeOf(index)
        val copied = guard.held { session.copy(PartNumber.of(index + 1), source, range).orFault() }
        tracker.advanced(range.length)
        copied
    }

    private suspend fun finished(session: UploadSession, parts: suspend () -> List<UploadedPart>): PutResult {
        var isFinished = false
        try {
            val result = session.complete(parts()).orFault()
            isFinished = true
            return result
        } finally {
            withContext(NonCancellable) { if (!isFinished) session.aborted(COPY, log) }
        }
    }

    private suspend fun single(
        source: CopySource,
        target: UploadTarget,
        size: Long,
        tracker: ProgressTracker,
    ): PutResult {
        tracker.planned(size, 1)
        val copied = guard.held { store.copy(target, source).orFault() }
        tracker.advanced(size)
        return copied
    }
}

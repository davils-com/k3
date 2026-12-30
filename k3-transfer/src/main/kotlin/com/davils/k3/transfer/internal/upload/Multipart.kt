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

import com.davils.k3.core.Limits
import com.davils.k3.core.failure.Failure
import com.davils.k3.transfer.TransferConfiguration
import com.davils.k3.transfer.checkpoint.Checkpoint
import com.davils.k3.transfer.checkpoint.CheckpointStore
import com.davils.k3.transfer.internal.engine.Fault
import com.davils.k3.transfer.internal.engine.PartPlan
import com.davils.k3.transfer.internal.engine.TransferLog
import com.davils.k3.transfer.internal.engine.aborted
import com.davils.k3.transfer.internal.engine.started
import com.davils.k3.transfer.internal.store.TransferStore
import com.davils.k3.transfer.internal.store.UploadSession
import com.davils.k3.transfer.internal.store.UploadTarget
import com.davils.kore.core.outcome.Outcome
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.withContext

private const val UPLOAD: String = "upload"

internal class Multipart(
    private val store: TransferStore,
    private val configuration: TransferConfiguration,
    private val log: TransferLog,
) {
    suspend fun open(target: UploadTarget, plan: PartPlan?): MultipartRun {
        val resumed = plan?.let { sized -> resumedOrNull(target, sized) }
        return resumed ?: started(target, plan)
    }

    private suspend fun started(target: UploadTarget, plan: PartPlan?): MultipartRun {
        val session = store.started(target)
        val checkpoint = plan?.let { sized ->
            Checkpoint(
                bucket = target.bucket,
                key = target.key,
                uploadId = session.uploadId,
                size = sized.size,
                partSize = sized.partSize,
            )
        }
        val saved = checkpoint?.let { found -> savedIn(session, found) }
        return MultipartRun(session, done = emptyMap(), checkpoints = saved)
    }

    private suspend fun savedIn(session: UploadSession, checkpoint: Checkpoint): CheckpointStore? {
        val checkpoints = configuration.checkpoints ?: return null
        var isAnswered = false
        try {
            val isSaved = checkpoints.save(checkpoint)
            isAnswered = true
            if (!isSaved) log.unsaved()
            return checkpoints.takeIf { isSaved }
        } finally {
            withContext(NonCancellable) { if (!isAnswered) session.aborted(UPLOAD, log) }
        }
    }

    private suspend fun resumedOrNull(target: UploadTarget, plan: PartPlan): MultipartRun? {
        val checkpoints = configuration.checkpoints ?: return null
        val stored = checkpoints.load(target.bucket, target.key)
        val checkpoint = stored?.takeIf { found -> isMatching(found, target, plan) }
        return checkpoint?.let { found -> listed(checkpoints, target, found) }
    }

    private fun isMatching(checkpoint: Checkpoint, target: UploadTarget, plan: PartPlan): Boolean =
        checkpoint.bucket == target.bucket &&
            checkpoint.key == target.key &&
            checkpoint.size == plan.size &&
            checkpoint.partSize == plan.partSize

    private suspend fun listed(
        checkpoints: CheckpointStore,
        target: UploadTarget,
        checkpoint: Checkpoint,
    ): MultipartRun? {
        val session = store.resume(target, checkpoint.uploadId)
        val parts = session.parts()
        val listed = parts.take(Limits.LAST_PART_NUMBER + 1).toList()
        val summaries = listed.map { outcome ->
            when (outcome) {
                is Outcome.Success -> outcome.value
                is Outcome.Failure -> return forgotten(outcome.failure, checkpoints, target)
            }
        }
        val done = summaries.associateBy { summary -> summary.partNumber }
        return MultipartRun(session, done = done, checkpoints = checkpoints)
    }

    private suspend fun forgotten(failure: Failure, checkpoints: CheckpointStore, target: UploadTarget): MultipartRun? {
        val isGone = failure is Failure.Service && failure.isNotFound
        if (!isGone) throw Fault(failure)
        checkpoints.remove(target.bucket, target.key)
        return null
    }
}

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

package com.davils.k3.transfer.internal.engine

import com.davils.k3.core.failure.Failure
import com.davils.k3.transfer.TransferJob
import com.davils.k3.transfer.TransferProgress
import com.davils.kore.core.outcome.Outcome
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.StateFlow

private const val CANCELLED: String = "the transfer was cancelled"

internal class Job<T>(private val deferred: Deferred<Outcome<T, Failure>>, tracker: ProgressTracker) :
    TransferJob<T> {
    override val progress: StateFlow<TransferProgress> = tracker.progress

    @OptIn(ExperimentalCoroutinesApi::class)
    override suspend fun await(): Outcome<T, Failure> {
        deferred.join()
        if (deferred.getCompletionExceptionOrNull() is CancellationException) {
            return Outcome.Failure(Failure.Refused(CANCELLED))
        }
        return deferred.await()
    }

    override fun cancel() {
        deferred.cancel()
    }

    override fun toString(): String = "TransferJob(${progress.value})"
}

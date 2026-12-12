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

import com.davils.k3.transfer.TransferProgress
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

private val initial: TransferProgress =
    TransferProgress(transferredBytes = 0, totalBytes = null, completedParts = 0, totalParts = null, isDone = false)

internal class ProgressTracker {
    private val state = MutableStateFlow(initial)

    val progress: StateFlow<TransferProgress> = state.asStateFlow()

    fun planned(bytes: Long?, parts: Int?) {
        state.update { current -> current.planned(bytes, parts) }
    }

    fun advanced(bytes: Long) {
        state.update { current -> current.advanced(bytes) }
    }

    fun done() {
        state.update(TransferProgress::done)
    }
}

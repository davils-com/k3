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
import com.davils.k3.transfer.internal.store.UploadSession
import com.davils.kore.core.failure.attempted
import com.davils.kore.core.outcome.Outcome

internal suspend fun UploadSession.aborted(operation: String, log: TransferLog) {
    val aborted = attempted { abort() }
    aborted.onFailure { thrown -> log.abandoned(operation, thrown.javaClass.simpleName) }
    val failure = (aborted.getOrNull() as? Outcome.Failure)?.failure ?: return
    val status = (failure as? Failure.Service)?.status
    val isGone = failure is Failure.Service && failure.isNotFound
    if (!isGone) log.abandoned(operation = operation, reason = failure.javaClass.simpleName, status = status)
}

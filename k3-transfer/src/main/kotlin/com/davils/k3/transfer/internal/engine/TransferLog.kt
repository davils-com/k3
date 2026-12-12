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
import com.davils.k3.transfer.TransferProgress
import com.davils.kore.kheck.Logger
import com.davils.kore.kheck.debug
import com.davils.kore.kheck.warn
import kotlin.time.Duration

private const val SUCCEEDED: String = "succeeded"

internal class TransferLog(logger: Logger) {
    private val logger: Logger = logger.child("transfer")

    fun finished(operation: String, progress: TransferProgress, failure: Failure?, elapsed: Duration) {
        logger.debug {
            field(name = "operation", value = operation)
            field(name = "outcome", value = failure?.run { javaClass.simpleName } ?: SUCCEEDED)
            field(name = "bytes", value = progress.transferredBytes)
            field(name = "parts", value = progress.completedParts)
            field(name = "elapsedMillis", value = elapsed.inWholeMilliseconds)
            "a transfer finished"
        }
    }

    fun unsaved() {
        logger.warn { "a checkpoint was not saved; the upload is aborted if it fails" }
    }
}

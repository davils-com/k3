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

import com.davils.k3.core.failure.ErrorCode
import com.davils.k3.core.failure.Failure
import com.davils.k3.transfer.TransferConfiguration
import com.davils.kontinuity.bulkhead.Bulkhead
import com.davils.kontinuity.bulkhead.BulkheadConfig
import com.davils.kontinuity.bulkhead.BulkheadFullException
import com.davils.kontinuity.bulkhead.bulkhead
import com.davils.kontinuity.bulkhead.bulkheadConfig
import com.davils.kontinuity.core.Environment
import com.davils.kontinuity.retry.Retry
import com.davils.kontinuity.retry.retry
import com.davils.kontinuity.retry.retryConfig

internal class PartGuard(name: String, configuration: TransferConfiguration, environment: Environment) {
    private val held: Bulkhead = bulkhead(
        name = name + PARTS,
        config = bulkheadConfig {
            maxConcurrentCalls = configuration.maxConcurrentParts
            maxWaitDuration = BulkheadConfig.HARD_WAIT
            maxWaitingCalls = BulkheadConfig.HARD_WAITING_CALLS
        },
        environment = environment,
    )

    private val repeated: Retry = retry(
        name = name + PARTS,
        config = retryConfig {
            maxAttempts = configuration.partAttempts
            failures { recordIf(::isCorrupted) }
        },
        environment = environment,
    )

    suspend fun <T> verified(block: suspend () -> T): T = repeated.execute { held(block) }

    suspend fun <T> held(block: suspend () -> T): T = try {
        held.execute(block)
    } catch (_: BulkheadFullException) {
        throw Fault(Failure.Rejected(SATURATED))
    }

    private fun isCorrupted(thrown: Throwable): Boolean {
        val failure = (thrown as? Fault)?.failure
        val isRejectedDigest = failure is Failure.Service && failure.code == ErrorCode.BadDigest
        return failure is Failure.ChecksumMismatch || isRejectedDigest || (thrown as? Fault)?.isCorrupted == true
    }

    companion object {
        const val SATURATED: String = "saturated"
        private const val PARTS: String = ".parts"
    }
}

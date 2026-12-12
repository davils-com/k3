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

package com.davils.k3.transfer

import com.davils.knot.shutdown.ShutdownPlanBuilder
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

private const val DRAIN_SUFFIX: String = "-drain"
private val margin: Duration = 1.seconds

/**
 * Takes [transfer] into a coordinated shutdown of Knot: it is drained in the drain phase, for at most [drainTimeout]
 * and never longer than the task has left. Register it before the client it uses, so that the running transfers end
 * before the client refuses their requests.
 *
 * @receiver the plan of the shutdown.
 * @param transfer the transfer.
 * @param drainTimeout how long the running transfers may take to end.
 * @param name the name of the task, which ends in `-drain`.
 * @throws IllegalArgumentException if [drainTimeout] is negative or infinite.
 * @since 1.0.0
 */
public fun ShutdownPlanBuilder<*>.transfers(
    transfer: Transfer,
    drainTimeout: Duration = 30.seconds,
    name: String = "k3-transfer",
) {
    require(!drainTimeout.isNegative() && drainTimeout.isFinite()) { "A timeout is finite and not negative" }
    drain {
        task(name + DRAIN_SUFFIX) {
            timeout = drainTimeout + margin
            action {
                val budget = minOf(a = drainTimeout, b = remaining - margin)
                transfer.drain(budget.coerceAtLeast(Duration.ZERO))
            }
        }
    }
}

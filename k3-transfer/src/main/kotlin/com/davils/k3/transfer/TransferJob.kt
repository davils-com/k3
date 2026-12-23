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

import com.davils.k3.core.failure.Failure
import com.davils.kore.core.outcome.Outcome
import kotlinx.coroutines.flow.StateFlow

/**
 * A transfer that runs in the scope its [Transfer] was given.
 *
 * @param T the result of the transfer.
 * @since 1.0.0
 */
public interface TransferJob<out T> {
    /**
     * How far the transfer has come; it ends with [TransferProgress.isDone] set.
     *
     * @since 1.0.0
     */
    public val progress: StateFlow<TransferProgress>

    /**
     * Waits for the transfer to end.
     *
     * An exception of the code a caller handed in, such as a sink, a flow of chunks or a checkpoint store, ends the
     * transfer and is rethrown here. A cancellation that such code throws while the transfer itself was not cancelled,
     * such as that of an expired `withTimeout`, is rethrown as the cause of an [IllegalStateException].
     *
     * @return the result, or the failure; a cancelled transfer fails with `Failure.Refused`.
     * @since 1.0.0
     */
    public suspend fun await(): Outcome<T, Failure>

    /**
     * Cancels the transfer; a multipart upload is aborted unless a checkpoint was kept for it.
     *
     * @since 1.0.0
     */
    public fun cancel()
}

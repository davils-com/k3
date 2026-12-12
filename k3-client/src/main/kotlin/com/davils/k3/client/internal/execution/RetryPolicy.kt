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

package com.davils.k3.client.internal.execution

import com.davils.k3.core.failure.Failure
import com.davils.k3.core.failure.FailureClass

internal class RetryPolicy(isUncertainRetried: Boolean) {
    private val uncertain: Set<FailureClass> = setOf(FailureClass.Transient, FailureClass.Uncertain)
    private val idempotent: Set<FailureClass> = uncertain.takeIf { isUncertainRetried } ?: setOf(FailureClass.Transient)
    private val readOnly: Retries = Retries { failure -> isRetryable(failure, uncertain) }
    private val repeatable: Retries = Retries { failure -> isRetryable(failure, idempotent) }
    private val unperformed: Retries = Retries(::isUnperformed)

    fun retried(request: Request): Retries {
        if (!request.isReplayable) return Retries.None
        return when (request.safety) {
            Safety.ReadOnly -> readOnly
            Safety.Idempotent -> repeatable
            Safety.Unsafe -> unperformed
        }
    }

    companion object {
        fun isRetryable(failure: Failure, retried: Set<FailureClass>): Boolean = when (failure) {
            is Failure.Service, is Failure.Transport -> failure.classification in retried

            is Failure.Tls, is Failure.ChecksumMismatch, is Failure.Credentials, is Failure.Rejected,
            is Failure.Refused, is Failure.Malformed, is Failure.TooLarge, is Failure.Invalid, is Failure.Storage,
            Failure.Closed,
            -> false
        }

        fun isUnperformed(failure: Failure): Boolean = when (failure) {
            is Failure.Transport -> !failure.isSent

            is Failure.Service -> failure.code.isThrottling

            is Failure.Tls, is Failure.ChecksumMismatch, is Failure.Credentials, is Failure.Rejected,
            is Failure.Refused, is Failure.Malformed, is Failure.TooLarge, is Failure.Invalid, is Failure.Storage,
            Failure.Closed,
            -> false
        }

        fun isServerFault(failure: Failure): Boolean = when (failure) {
            is Failure.Transport, is Failure.Tls -> true

            is Failure.Service -> failure.classification == FailureClass.Transient

            is Failure.ChecksumMismatch, is Failure.Credentials, is Failure.Rejected, is Failure.Refused,
            is Failure.Malformed, is Failure.TooLarge, is Failure.Invalid, is Failure.Storage, Failure.Closed,
            -> false
        }
    }
}

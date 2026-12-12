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

package com.davils.k3.client.internal.engine

import com.davils.k3.core.failure.Failure
import com.davils.kore.core.outcome.Outcome
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

internal object Pages {
    fun <P, T, M> of(
        fetch: suspend (M?) -> Outcome<P, Failure>,
        items: (P) -> List<T>,
        next: (P) -> M?,
    ): Flow<Outcome<T, Failure>> = flow {
        var marker: M? = null
        var isMore = true
        while (isMore) {
            when (val page = fetch(marker)) {
                is Outcome.Success -> {
                    items(page.value).forEach { item -> emit(Outcome.Success(item)) }
                    marker = next(page.value)
                    isMore = marker != null
                }

                is Outcome.Failure -> {
                    emit(Outcome.Failure(page.failure))
                    isMore = false
                }
            }
        }
    }
}

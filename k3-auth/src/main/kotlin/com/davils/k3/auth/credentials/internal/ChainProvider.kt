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

package com.davils.k3.auth.credentials.internal

import com.davils.k3.auth.credentials.Credentials
import com.davils.k3.auth.credentials.CredentialsProvider
import com.davils.k3.core.failure.Failure
import com.davils.kore.core.outcome.Outcome

private const val SEPARATOR: String = "; "

internal class ChainProvider(private val providers: List<CredentialsProvider>) : CredentialsProvider {
    init {
        require(providers.isNotEmpty()) { "A chain of credentials needs at least one provider" }
    }

    override suspend fun resolve(): Outcome<Credentials, Failure.Credentials> {
        val reasons = mutableListOf<String>()
        for (provider in providers) {
            val result = provider.resolve()
            val failure = result as? Outcome.Failure ?: return result
            reasons += failure.failure.reason
        }
        return Outcome.Failure(Failure.Credentials(reasons.joinToString(SEPARATOR)))
    }
}

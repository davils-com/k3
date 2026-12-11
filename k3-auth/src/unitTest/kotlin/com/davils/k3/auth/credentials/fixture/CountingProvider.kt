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

package com.davils.k3.auth.credentials.fixture

import com.davils.k3.auth.credentials.Credentials
import com.davils.k3.auth.credentials.CredentialsProvider
import com.davils.k3.core.failure.Failure
import com.davils.kore.core.outcome.Outcome

internal class CountingProvider(private val results: List<Outcome<Credentials, Failure.Credentials>>) :
    CredentialsProvider {
    var calls: Int = 0

    override suspend fun resolve(): Outcome<Credentials, Failure.Credentials> =
        results[minOf(a = calls++, b = results.lastIndex)]
}

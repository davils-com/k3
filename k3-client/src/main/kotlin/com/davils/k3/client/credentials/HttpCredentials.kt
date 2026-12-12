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

package com.davils.k3.client.credentials

import com.davils.k3.auth.credentials.Credentials
import com.davils.k3.auth.credentials.CredentialsProvider
import com.davils.k3.client.internal.credentials.CredentialsTransport
import com.davils.k3.core.failure.Failure
import com.davils.kore.core.outcome.Outcome

/**
 * Credentials a service hands out over HTTP: STS, the instance metadata service of EC2 or the credentials endpoint
 * of a container. They are cached and refreshed shortly before they expire; concurrent callers share one refresh.
 * Closing releases the connections.
 *
 * Every function is safe to call from several coroutines at once.
 *
 * @property name what the credentials come from.
 * @since 1.0.0
 */
public class HttpCredentials internal constructor(
    public val name: String,
    private val provider: CredentialsProvider,
    private val transport: CredentialsTransport,
) : CredentialsProvider, AutoCloseable {
    override suspend fun resolve(): Outcome<Credentials, Failure.Credentials> = provider.resolve()

    override fun close() {
        transport.close()
    }

    override fun toString(): String = "HttpCredentials($name)"
}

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
package com.davils.k3.fixture.client

import com.davils.k3.auth.credentials.Credentials
import com.davils.k3.auth.credentials.staticCredentials
import com.davils.k3.client.Client
import com.davils.k3.client.ClientBuilder
import com.davils.k3.client.client
import com.davils.k3.core.model.BucketName
import com.davils.k3.fixture.pki.TestPki
import com.davils.k3.fixture.server.BrokenServer
import com.davils.k3.fixture.server.RustFsContainer
import com.davils.k3.fixture.server.RustFsServer
import com.davils.krypt.core.SecretText
import kotlin.concurrent.atomics.AtomicInt
import kotlin.concurrent.atomics.ExperimentalAtomicApi
import kotlin.concurrent.atomics.incrementAndFetch

@OptIn(ExperimentalAtomicApi::class)
public object TestClients {
    private val buckets = AtomicInt(0)

    public val credentials: Credentials
        get() = checkNotNull(
            Credentials.ofOrNull(
                accessKeyId = RustFsContainer.ACCESS_KEY,
                secretAccessKey = SecretText.of(RustFsContainer.SECRET_KEY),
            ),
        ) { "The RustFS credentials are valid" }

    public fun plain(server: RustFsServer, configure: ClientBuilder.() -> Unit = {}): Client = client {
        endpoint = server.endpoint
        isPlainHttpAllowed = true
        credentials = staticCredentials(this@TestClients.credentials)
        configure()
    }

    public fun broken(server: BrokenServer, configure: ClientBuilder.() -> Unit = {}): Client = client {
        endpoint = server.endpoint
        isPlainHttpAllowed = true
        credentials = staticCredentials(this@TestClients.credentials)
        configure()
    }

    public suspend fun secured(server: RustFsServer, configure: ClientBuilder.() -> Unit = {}): Client {
        val context = TestPki.shared().context()
        return client {
            endpoint = server.endpoint
            tls = context
            credentials = staticCredentials(this@TestClients.credentials)
            configure()
        }
    }

    public fun bucket(): BucketName {
        val process = ProcessHandle.current().pid()
        return BucketName.parse("k3-$process-${buckets.incrementAndFetch()}")
    }
}

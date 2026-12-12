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
package com.davils.k3.fixture.server

import com.davils.k3.fixture.pki.TestPki
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

public object Servers {
    private const val LOCAL_ADDRESS: String = "127.0.0.1"

    private val lock = Mutex()
    private var securedServer: RustFsServer? = null

    public val plain: RustFsServer by lazy { RustFsServer(RustFsContainer(), isSecured = false).started() }

    public suspend fun secured(): RustFsServer = lock.withLock {
        securedServer ?: securedOf(TestPki.shared()).also { server -> securedServer = server }
    }

    private suspend fun securedOf(pki: TestPki): RustFsServer {
        val material = pki.server(listOf(TestPki.HOST, LOCAL_ADDRESS))
        return RustFsServer(RustFsContainer(material), isSecured = true).started()
    }
}

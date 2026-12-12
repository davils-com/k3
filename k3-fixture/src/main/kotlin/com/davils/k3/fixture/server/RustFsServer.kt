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

import com.davils.k3.core.endpoint.Endpoint

public class RustFsServer(private val container: RustFsContainer, public val isSecured: Boolean) : AutoCloseable {
    public val endpoint: Endpoint
        get() {
            val scheme = "https".takeIf { isSecured } ?: "http"
            return Endpoint.parse("$scheme://${container.host}:${container.getMappedPort(RustFsContainer.PORT)}")
        }

    public fun started(): RustFsServer {
        if (!container.isRunning) container.start()
        return this
    }

    override fun close() {
        container.stop()
    }

    override fun toString(): String = "RustFsServer($endpoint)"
}

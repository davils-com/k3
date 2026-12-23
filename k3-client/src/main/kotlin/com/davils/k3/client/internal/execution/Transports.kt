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

import com.davils.k3.client.ClientConfiguration
import com.davils.k3.client.internal.transport.EngineContext
import io.ktor.client.HttpClient
import io.ktor.client.HttpClientConfig
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.engine.java.Java
import io.ktor.client.plugins.HttpTimeout
import java.net.http.HttpClient as JdkHttpClient

internal object Transports {
    fun of(configuration: ClientConfiguration): HttpClient = HttpClient(Java) {
        configured(this, configuration)
        engine {
            protocolVersion = JdkHttpClient.Version.HTTP_1_1
            config { secured(this, configuration) }
        }
    }

    fun secured(builder: JdkHttpClient.Builder, configuration: ClientConfiguration) {
        builder.followRedirects(JdkHttpClient.Redirect.NEVER)
        val context = configuration.tls ?: return
        builder.sslContext(EngineContext(context))
        builder.sslParameters(context.parameters())
    }

    fun connected(engine: HttpClientEngine?, configuration: ClientConfiguration): HttpClient {
        if (engine == null) return of(configuration)
        return of(engine, configuration)
    }

    fun of(engine: HttpClientEngine, configuration: ClientConfiguration): HttpClient =
        HttpClient(engine) { configured(this, configuration) }

    private fun configured(config: HttpClientConfig<*>, configuration: ClientConfiguration) {
        config.expectSuccess = false
        config.followRedirects = false
        config.install(HttpTimeout) {
            connectTimeoutMillis = configuration.connectTimeout.inWholeMilliseconds
            socketTimeoutMillis = configuration.socketTimeout.inWholeMilliseconds
            requestTimeoutMillis = configuration.requestTimeout.inWholeMilliseconds
        }
    }
}

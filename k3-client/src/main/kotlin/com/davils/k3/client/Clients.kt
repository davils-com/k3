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

package com.davils.k3.client

import io.ktor.client.engine.HttpClientEngine

/**
 * Makes a client of an S3 service, connected through the HTTP client of the JDK.
 *
 * ```kotlin
 * val client = client {
 *     endpoint = Endpoint.parse("https://s3.eu-central-1.amazonaws.com")
 *     region = Region.EuCentral1
 *     credentials = cachedCredentials(environmentCredentials())
 *     tls = tlsContext
 * }
 * ```
 *
 * @param configure describes the client.
 * @return the client; nothing is connected until the first call.
 * @throws com.davils.kore.core.validation.report.ValidationException if the description has errors; every error is
 *   reported at once.
 * @since 1.0.0
 */
public fun client(configure: ClientBuilder.() -> Unit): Client {
    val configuration = configurationOf(configure)
    return Client(configuration, engine = null)
}

internal fun client(engine: HttpClientEngine, configure: ClientBuilder.() -> Unit): Client {
    val configuration = configurationOf(configure)
    return Client(configuration, engine)
}

private fun configurationOf(configure: ClientBuilder.() -> Unit): ClientConfiguration {
    val builder = ClientBuilder()
    builder.configure()
    return builder.build()
}

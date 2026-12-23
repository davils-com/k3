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

package com.davils.k3.client.internal.credentials

import com.davils.k3.client.internal.execution.Answer
import com.davils.k3.client.internal.transport.EngineContext
import com.davils.k3.core.failure.Failure
import com.davils.kapi.runtime.client.ApiClient
import com.davils.kapi.runtime.client.apiClient
import com.davils.kapi.runtime.client.call.Call
import com.davils.kapi.runtime.client.call.Exchange
import com.davils.kapi.runtime.client.call.Timeout
import com.davils.kapi.runtime.core.destination.DestinationPolicy
import com.davils.kore.core.outcome.Outcome
import com.davils.krypt.tls.TlsContext
import io.ktor.client.HttpClient
import io.ktor.client.HttpClientConfig
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.engine.java.Java
import kotlin.time.Duration
import java.net.http.HttpClient as JdkHttpClient

private const val RESPONSE_LIMIT: Long = 64L * 1_024

internal class CredentialsTransport(
    private val name: String,
    engine: HttpClientEngine?,
    tls: TlsContext?,
    timeout: Duration,
    destinations: DestinationPolicy,
) : AutoCloseable {
    private val http: HttpClient = httpOf(engine, tls)

    private val api: ApiClient = apiClient(http) {
        this.name = "k3.credentials"
        maxResponseBytes = RESPONSE_LIMIT
        this.timeout = Timeout(request = timeout, connect = timeout, socket = timeout)
        isDefaultResilience = false
        isDefaultProtection = false
        this.destinations = destinations
    }

    suspend fun exchange(call: Call): Outcome<Answer, Failure.Credentials> = when (val exchange = api.execute(call)) {
        is Exchange.Failed -> Outcome.Failure(Failure.Credentials("$name could not be reached"))
        is Exchange.Answered -> answered(Answer(exchange.status, exchange.headers, exchange.content))
    }

    override fun close() {
        http.close()
    }

    private fun answered(answer: Answer): Outcome<Answer, Failure.Credentials> {
        val failure = Failure.Credentials("$name answered with status ${answer.status}")
        return Outcome.Success(answer).takeIf { answer.isSuccess } ?: Outcome.Failure(failure)
    }

    private companion object {
        fun httpOf(engine: HttpClientEngine?, tls: TlsContext?): HttpClient {
            if (engine != null) return HttpClient(engine) { configured(this) }
            return HttpClient(Java) {
                configured(this)
                engine {
                    config {
                        followRedirects(JdkHttpClient.Redirect.NEVER)
                        tls?.let { context ->
                            sslContext(EngineContext(context))
                            sslParameters(context.parameters())
                        }
                    }
                }
            }
        }

        fun configured(config: HttpClientConfig<*>) {
            config.expectSuccess = false
            config.followRedirects = false
        }
    }
}

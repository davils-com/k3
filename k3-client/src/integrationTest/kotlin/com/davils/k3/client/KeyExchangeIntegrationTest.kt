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

import com.davils.k3.auth.credentials.staticCredentials
import com.davils.k3.client.fixture.failure
import com.davils.k3.client.fixture.value
import com.davils.k3.core.endpoint.Endpoint
import com.davils.k3.core.failure.Failure
import com.davils.k3.fixture.client.TestClients
import com.davils.k3.fixture.pki.TestPki
import com.davils.krypt.tls.NamedGroup
import com.davils.krypt.tls.TlsConfigurationBuilder
import com.davils.krypt.tls.TlsContext
import com.davils.krypt.tls.TlsRole
import com.sun.net.httpserver.HttpsConfigurator
import com.sun.net.httpserver.HttpsParameters
import com.sun.net.httpserver.HttpsServer
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import java.net.InetAddress
import java.net.InetSocketAddress

private const val HTTP_OK: Int = 200
private const val NO_BODY: Long = -1
private val classical: List<NamedGroup> = listOf(NamedGroup.X25519)

private fun serverOf(context: TlsContext): HttpsServer {
    val server = HttpsServer.create(InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0)
    server.httpsConfigurator = object : HttpsConfigurator(context.sslContext) {
        override fun configure(parameters: HttpsParameters) {
            parameters.setSSLParameters(context.parameters())
        }
    }
    server.createContext("/") { exchange ->
        exchange.sendResponseHeaders(HTTP_OK, NO_BODY)
        exchange.close()
    }
    server.start()
    return server
}

private suspend fun usingClassicalServer(
    configure: TlsConfigurationBuilder.() -> Unit,
    test: suspend (Client) -> Unit,
) {
    val pki = TestPki.shared()
    val identity = pki.serverIdentity()
    val server = serverOf(pki.context(identity, TlsRole.Server) { namedGroups = classical })
    val client = client {
        endpoint = Endpoint.parse("https://localhost:${server.address.port}")
        tls = pki.context(configure = configure)
        credentials = staticCredentials(TestClients.credentials)
    }
    try {
        client.use { connected -> test(connected) }
    } finally {
        server.stop(0)
    }
}

class KeyExchangeIntegrationTest : FunSpec({
    context("a server without a hybrid key exchange") {
        test("is refused by the defaults of krypt instead of falling back to a classical one") {
            usingClassicalServer(configure = {}) { client ->
                val outcome = client.buckets.exists(TestClients.bucket())

                outcome.failure().shouldBeInstanceOf<Failure.Tls>()
            }
        }

        test("is reached when the TLS context names a classical group") {
            usingClassicalServer(configure = { namedGroups = classical }) { client ->
                client.buckets.exists(TestClients.bucket()).value() shouldBe true
            }
        }
    }
})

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

package com.davils.k3.client.internal.transport

import com.davils.k3.client.fixture.tlsContext
import com.davils.krypt.tls.NamedGroup
import com.davils.krypt.tls.TlsContext
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldNotBeEmpty
import io.kotest.matchers.shouldBe

private const val HTTPS: Int = 443

private fun groupsOf(context: TlsContext): List<List<String>> {
    val wrapped = EngineContext(context)
    val engines = listOf(wrapped.createSSLEngine(), wrapped.createSSLEngine("localhost", HTTPS))
    return engines.map { engine -> engine.sslParameters.namedGroups.toList() }
}

class EngineContextTest : FunSpec({
    test("gives every engine only the hybrid key exchanges of krypt by default") {
        groupsOf(tlsContext()).forEach { groups ->
            groups.shouldNotBeEmpty()
            groups.all { group -> "MLKEM" in group } shouldBe true
        }
    }

    test("keeps the groups of the context after the client of the JDK set parameters without groups") {
        val engine = EngineContext(tlsContext()).createSSLEngine()
        val before = engine.sslParameters.namedGroups.toList()
        val withoutGroups = engine.sslParameters
        withoutGroups.namedGroups = null

        engine.sslParameters = withoutGroups

        engine.sslParameters.namedGroups.toList() shouldBe before
    }

    test("offers the classical groups a context names, in its order") {
        val named = listOf(NamedGroup.X25519MlKem768, NamedGroup.X25519, NamedGroup.Secp256r1)
        val context = tlsContext { namedGroups = named }

        groupsOf(context).forEach { groups -> groups shouldBe named.map { group -> group.groupName } }
    }

    test("shares the sessions and parameters of the context and refuses sockets, which would lose its groups") {
        val context = tlsContext()
        val wrapped = EngineContext(context)

        wrapped.clientSessionContext shouldBe context.sslContext.clientSessionContext
        wrapped.serverSessionContext shouldBe context.sslContext.serverSessionContext
        wrapped.defaultSSLParameters.namedGroups shouldBe context.parameters().namedGroups
        wrapped.supportedSSLParameters.protocols shouldBe context.sslContext.supportedSSLParameters.protocols
        shouldThrow<UnsupportedOperationException> { wrapped.socketFactory }
        shouldThrow<UnsupportedOperationException> { wrapped.serverSocketFactory }
        shouldThrow<UnsupportedOperationException> { wrapped.init(null, null, null) }
    }
})

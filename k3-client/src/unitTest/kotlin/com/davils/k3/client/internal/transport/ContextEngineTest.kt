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
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import java.io.IOException
import java.nio.ByteBuffer
import java.util.function.BiFunction

private const val PORT: Int = 443
private const val CLOSING_RECORDS: Int = 2
private const val HTTP_2: String = "h2"
private const val TLS_1_3: String = "TLSv1.3"
private const val HTTPS: String = "HTTPS"
private const val X25519: String = "x25519"
private const val ED25519: String = "ed25519"
private const val HOST: String = "s3.example.com"

class ContextEngineTest : FunSpec({
    context("the parameters") {
        test("keep the groups and signature schemes of the context when the new ones name none") {
            val inner = tlsContext().createEngine(HOST, PORT)
            val groups = inner.sslParameters.namedGroups.toList()
            val schemes = inner.sslParameters.signatureSchemes.toList()
            val engine = ContextEngine(inner)
            val unnamed = engine.sslParameters
            unnamed.namedGroups = null
            unnamed.signatureSchemes = null
            unnamed.applicationProtocols = arrayOf(HTTP_2)
            unnamed.endpointIdentificationAlgorithm = HTTPS

            engine.sslParameters = unnamed

            val applied = inner.sslParameters
            applied.namedGroups.toList() shouldBe groups
            applied.signatureSchemes.toList() shouldBe schemes
            applied.applicationProtocols.toList() shouldContainExactly listOf(HTTP_2)
            applied.endpointIdentificationAlgorithm shouldBe HTTPS
        }

        test("take the groups and signature schemes the new ones name") {
            val engine = ContextEngine(tlsContext().createEngine(HOST, PORT))
            val named = engine.sslParameters
            named.namedGroups = arrayOf(X25519)
            named.signatureSchemes = arrayOf(ED25519)

            engine.sslParameters = named

            engine.sslParameters.namedGroups.toList() shouldContainExactly listOf(X25519)
            engine.sslParameters.signatureSchemes.toList() shouldContainExactly listOf(ED25519)
        }
    }

    context("everything else") {
        test("reaches the engine of the context and is read from it") {
            val inner = tlsContext().createEngine(HOST, PORT)
            val engine = ContextEngine(inner)
            val suites = arrayOf(engine.enabledCipherSuites.first())

            engine.enabledCipherSuites = suites
            engine.enabledProtocols = arrayOf(TLS_1_3)
            engine.enableSessionCreation = false
            engine.handshakeApplicationProtocolSelector = BiFunction { _, offered -> offered.first() }

            inner.enabledCipherSuites.toList() shouldBe suites.toList()
            engine.enabledProtocols.toList() shouldContainExactly listOf(TLS_1_3)
            engine.enableSessionCreation shouldBe false
            engine.handshakeApplicationProtocolSelector shouldBe inner.handshakeApplicationProtocolSelector
            engine.supportedCipherSuites shouldBe inner.supportedCipherSuites
            engine.supportedProtocols shouldBe inner.supportedProtocols
            engine.peerHost shouldBe HOST
            engine.peerPort shouldBe PORT
            engine.session shouldBe inner.session
        }

        test("keeps the side and the client authentication of a server") {
            val inner = tlsContext().createEngine(HOST, PORT)
            val engine = ContextEngine(inner)

            engine.useClientMode = false
            engine.needClientAuth = true
            val isNeeded = engine.needClientAuth
            engine.wantClientAuth = true

            engine.useClientMode shouldBe false
            isNeeded shouldBe true
            engine.wantClientAuth shouldBe true
            inner.wantClientAuth shouldBe true
        }

        test("runs the handshake on the engine of the context until it is closed") {
            val engine = ContextEngine(tlsContext().createEngine(HOST, PORT))
            val target = ByteBuffer.allocate(engine.session.packetBufferSize)

            engine.beginHandshake()
            val wrapped = engine.wrap(ByteBuffer.allocate(0), target)
            val answer = ByteBuffer.allocate(engine.session.applicationBufferSize)
            val unwrapped = engine.unwrap(ByteBuffer.allocate(0), answer)

            wrapped.bytesProduced() shouldBe target.position()
            unwrapped.status.name shouldBe "BUFFER_UNDERFLOW"
            engine.handshakeStatus.name shouldBe "NEED_UNWRAP"
            engine.handshakeSession.shouldBeNull()
            engine.handshakeApplicationProtocol.shouldBeNull()
            engine.applicationProtocol.shouldBeNull()
            engine.delegatedTask.shouldBeNull()

            engine.closeOutbound()
            shouldThrow<IOException> { engine.closeInbound() }
            engine.isInboundDone shouldBe true
            repeat(CLOSING_RECORDS) {
                target.clear()
                engine.wrap(ByteBuffer.allocate(0), target)
            }
            engine.isOutboundDone shouldBe true
        }
    }
})

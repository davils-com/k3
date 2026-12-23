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

import java.nio.ByteBuffer
import javax.net.ssl.SSLEngine
import javax.net.ssl.SSLEngineResult
import javax.net.ssl.SSLSession

internal open class ForwardingEngine(private val engine: SSLEngine) : SSLEngine(engine.peerHost, engine.peerPort) {
    override fun wrap(sources: Array<out ByteBuffer>, offset: Int, length: Int, target: ByteBuffer): SSLEngineResult =
        engine.wrap(sources, offset, length, target)

    override fun unwrap(
        source: ByteBuffer,
        targets: Array<out ByteBuffer>,
        offset: Int,
        length: Int,
    ): SSLEngineResult = engine.unwrap(source, targets, offset, length)

    override fun getDelegatedTask(): Runnable? = engine.delegatedTask

    override fun beginHandshake(): Unit = engine.beginHandshake()

    override fun getHandshakeStatus(): SSLEngineResult.HandshakeStatus = engine.handshakeStatus

    override fun closeInbound(): Unit = engine.closeInbound()

    override fun isInboundDone(): Boolean = engine.isInboundDone

    override fun closeOutbound(): Unit = engine.closeOutbound()

    override fun isOutboundDone(): Boolean = engine.isOutboundDone

    override fun getSession(): SSLSession = engine.session

    override fun getSupportedCipherSuites(): Array<String> = engine.supportedCipherSuites

    override fun getEnabledCipherSuites(): Array<String> = engine.enabledCipherSuites

    override fun setEnabledCipherSuites(suites: Array<out String>) {
        engine.enabledCipherSuites = suites
    }

    override fun getSupportedProtocols(): Array<String> = engine.supportedProtocols

    override fun getEnabledProtocols(): Array<String> = engine.enabledProtocols

    override fun setEnabledProtocols(protocols: Array<out String>) {
        engine.enabledProtocols = protocols
    }

    override fun getUseClientMode(): Boolean = engine.useClientMode

    override fun setUseClientMode(mode: Boolean) {
        engine.useClientMode = mode
    }

    override fun getNeedClientAuth(): Boolean = engine.needClientAuth

    override fun setNeedClientAuth(need: Boolean) {
        engine.needClientAuth = need
    }

    override fun getWantClientAuth(): Boolean = engine.wantClientAuth

    override fun setWantClientAuth(want: Boolean) {
        engine.wantClientAuth = want
    }

    override fun getEnableSessionCreation(): Boolean = engine.enableSessionCreation

    override fun setEnableSessionCreation(flag: Boolean) {
        engine.enableSessionCreation = flag
    }
}

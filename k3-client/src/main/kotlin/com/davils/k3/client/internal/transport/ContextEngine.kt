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

import java.util.function.BiFunction
import javax.net.ssl.SSLEngine
import javax.net.ssl.SSLParameters
import javax.net.ssl.SSLSession

internal class ContextEngine(private val engine: SSLEngine) : ForwardingEngine(engine) {
    private val initial: SSLParameters = engine.sslParameters

    override fun getSSLParameters(): SSLParameters = engine.sslParameters

    override fun setSSLParameters(parameters: SSLParameters) {
        engine.sslParameters = parameters
        val applied = engine.sslParameters
        applied.namedGroups = parameters.namedGroups ?: initial.namedGroups
        applied.signatureSchemes = parameters.signatureSchemes ?: initial.signatureSchemes
        engine.sslParameters = applied
    }

    override fun getHandshakeSession(): SSLSession? = engine.handshakeSession

    override fun getApplicationProtocol(): String? = engine.applicationProtocol

    override fun getHandshakeApplicationProtocol(): String? = engine.handshakeApplicationProtocol

    override fun getHandshakeApplicationProtocolSelector(): BiFunction<SSLEngine, List<String>, String>? =
        engine.handshakeApplicationProtocolSelector

    override fun setHandshakeApplicationProtocolSelector(selector: BiFunction<SSLEngine, List<String>, String>?) {
        engine.handshakeApplicationProtocolSelector = selector
    }
}

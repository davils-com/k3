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

import com.davils.krypt.tls.TlsContext
import java.security.SecureRandom
import javax.net.ssl.KeyManager
import javax.net.ssl.SSLContextSpi
import javax.net.ssl.SSLEngine
import javax.net.ssl.SSLParameters
import javax.net.ssl.SSLServerSocketFactory
import javax.net.ssl.SSLSessionContext
import javax.net.ssl.SSLSocketFactory
import javax.net.ssl.TrustManager

private const val ENGINES_ONLY: String = "Only engines carry the groups and signature schemes of the TLS context"
private const val INITIALIZED: String = "The TLS context was initialized by krypt"

internal class EngineContextSpi(private val context: TlsContext) : SSLContextSpi() {
    override fun engineInit(
        keys: Array<out KeyManager>?,
        trust: Array<out TrustManager>?,
        random: SecureRandom?,
    ): Unit = throw UnsupportedOperationException(INITIALIZED)

    override fun engineGetSocketFactory(): SSLSocketFactory = throw UnsupportedOperationException(ENGINES_ONLY)

    override fun engineGetServerSocketFactory(): SSLServerSocketFactory =
        throw UnsupportedOperationException(ENGINES_ONLY)

    override fun engineCreateSSLEngine(): SSLEngine = ContextEngine(context.createEngine())

    override fun engineCreateSSLEngine(host: String, port: Int): SSLEngine =
        ContextEngine(context.createEngine(host, port))

    override fun engineGetServerSessionContext(): SSLSessionContext = context.sslContext.serverSessionContext

    override fun engineGetClientSessionContext(): SSLSessionContext = context.sslContext.clientSessionContext

    override fun engineGetDefaultSSLParameters(): SSLParameters = context.parameters()

    override fun engineGetSupportedSSLParameters(): SSLParameters = context.sslContext.supportedSSLParameters
}

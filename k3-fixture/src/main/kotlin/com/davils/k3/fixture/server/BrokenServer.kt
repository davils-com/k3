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
import com.davils.krypt.tls.TlsContext
import java.io.InputStream
import java.net.InetAddress
import java.net.ServerSocket
import java.net.Socket
import java.net.SocketException
import java.util.concurrent.CopyOnWriteArrayList
import kotlin.concurrent.atomics.AtomicInt
import kotlin.concurrent.atomics.ExperimentalAtomicApi
import kotlin.concurrent.atomics.incrementAndFetch

private const val HEAD_END: String = "\r\n\r\n"
private const val CONTENT_LENGTH: String = "content-length:"

@OptIn(ExperimentalAtomicApi::class)
public class BrokenServer(private val tls: TlsContext? = null, private val answer: (Int) -> BrokenAnswer) :
    AutoCloseable {
    private val listener = ServerSocket(0, 0, InetAddress.getLoopbackAddress())
    private val connections: MutableList<Socket> = CopyOnWriteArrayList()
    private val served = AtomicInt(0)

    public val requests: Int get() = served.load()

    public val endpoint: Endpoint
        get() {
            val scheme = "https".takeIf { tls != null } ?: "http"
            return Endpoint.parse("$scheme://localhost:${listener.localPort}")
        }

    public fun started(): BrokenServer {
        Thread.startVirtualThread { untilClosed(::acceptAll) }
        return this
    }

    override fun close() {
        listener.close()
        connections.forEach(Socket::close)
    }

    override fun toString(): String = "BrokenServer($endpoint)"

    private fun acceptAll() {
        while (!listener.isClosed) {
            val connection = listener.accept()
            connections += connection
            Thread.startVirtualThread { untilClosed { serve(connection) } }
        }
    }

    private fun untilClosed(block: () -> Unit) {
        try {
            block()
        } catch (_: SocketException) {
            return
        }
    }

    private fun serve(connection: Socket) {
        val spoken = tls?.let { context -> securedOf(connection, context) } ?: connection
        readRequest(spoken.getInputStream())
        val reply = answer(served.incrementAndFetch())
        val output = spoken.getOutputStream()
        output.write(reply.bytes())
        output.flush()
        if (reply.ending == Ending.Reset) connection.setSoLinger(true, 0)
        if (reply.ending != Ending.Silent) connection.close()
    }

    private fun securedOf(connection: Socket, context: TlsContext): Socket {
        val factory = context.sslContext.socketFactory
        return factory.createSocket(connection, null, false)
    }

    private fun readRequest(input: InputStream) {
        val head = StringBuilder()
        while (!head.endsWith(HEAD_END)) head.append(input.read().toChar())
        val lines = head.lines()
        val declared = lines.firstOrNull { line -> line.startsWith(CONTENT_LENGTH, ignoreCase = true) }
        val length = declared.orEmpty().substringAfter(':')
        input.readNBytes(length.trim().toIntOrNull() ?: 0)
    }
}

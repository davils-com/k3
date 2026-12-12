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

package com.davils.k3.client.fixture

import com.davils.kore.core.failure.attempted
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.toByteArray
import io.ktor.http.HeadersImpl
import io.ktor.http.HttpStatusCode
import io.ktor.http.content.OutgoingContent
import io.ktor.utils.io.ByteChannel
import io.ktor.utils.io.toByteArray
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import java.util.concurrent.ConcurrentLinkedQueue
import java.util.concurrent.CopyOnWriteArrayList

internal class S3Mock {
    private val replies: ConcurrentLinkedQueue<(Seen) -> Reply> = ConcurrentLinkedQueue()

    val requests: MutableList<Seen> = CopyOnWriteArrayList()

    var fallback: (Seen) -> Reply = { Reply(status = 500, body = "") }

    val engine: MockEngine = MockEngine { request ->
        val seen = Seen(
            method = request.method.value,
            url = request.url.toString(),
            path = request.url.encodedPath,
            query = request.url.encodedQuery,
            host = request.url.host,
            headers = request.headers.entries().associate { (name, values) ->
                name.lowercase() to values.joinToString(
                    ",",
                )
            },
            contentType = request.body.contentType?.toString(),
            body = bytesOf(request.body),
        )
        requests += seen
        val reply = replies.poll()?.invoke(seen) ?: fallback(seen)
        val headers = reply.headers.map { (name, value) -> name to listOf(value) }
        respond(
            content = reply.body,
            status = HttpStatusCode.fromValue(reply.status),
            headers = HeadersImpl(headers.toMap()),
        )
    }

    val last: Seen get() = requests.last()

    fun reply(status: Int = 200, body: String = "", headers: Map<String, String> = emptyMap()) {
        replies += { Reply(status = status, body = body.encodeToByteArray(), headers = headers) }
    }

    fun replyBytes(status: Int = 200, body: ByteArray, headers: Map<String, String> = emptyMap()) {
        replies += { Reply(status = status, body = body, headers = headers) }
    }

    fun replyWith(answer: (Seen) -> Reply) {
        replies += answer
    }

    private suspend fun bytesOf(content: OutgoingContent): ByteArray {
        val written = content as? OutgoingContent.WriteChannelContent ?: return content.toByteArray()
        val channel = ByteChannel()
        return coroutineScope {
            launch {
                val result = attempted { written.writeTo(channel) }
                result.exceptionOrNull()?.let(channel::cancel) ?: channel.flushAndClose()
            }
            channel.toByteArray()
        }
    }
}

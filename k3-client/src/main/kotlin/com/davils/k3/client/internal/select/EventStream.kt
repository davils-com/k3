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

package com.davils.k3.client.internal.select

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.io.Buffer
import kotlinx.io.bytestring.ByteString
import kotlinx.io.readByteString
import kotlinx.io.write

internal object EventStream {
    fun messages(chunks: Flow<ByteString>): Flow<EventMessage> = flow {
        Buffer().use { buffer ->
            chunks.collect { chunk ->
                buffer.write(chunk)
                completed(buffer).forEach { message -> emit(message) }
            }
            if (!buffer.exhausted()) throw EventMessages.malformed("the event stream ended inside a message")
        }
    }

    private fun completed(buffer: Buffer): List<EventMessage> {
        val messages = mutableListOf<EventMessage>()
        var total = lengthOf(buffer)
        while (total != null && buffer.size >= total) {
            messages += EventMessages.read(buffer.readByteString(total))
            total = lengthOf(buffer)
        }
        return messages
    }

    private fun lengthOf(buffer: Buffer): Int? {
        if (buffer.size < Int.SIZE_BYTES) return null
        val total = buffer.peek().readInt()
        val isPlausible = total in EventMessages.SMALLEST..EventMessages.LARGEST
        return total.takeIf { isPlausible } ?: throw EventMessages.malformed("an event message has no plausible length")
    }
}

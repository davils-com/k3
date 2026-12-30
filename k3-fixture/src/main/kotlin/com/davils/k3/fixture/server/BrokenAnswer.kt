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

private const val LINE_END: String = "\r\n"

public class BrokenAnswer(private val head: String, private val body: ByteArray, public val ending: Ending) {
    internal fun bytes(): ByteArray {
        val opening = head + LINE_END.takeIf { head.isNotEmpty() }.orEmpty()
        return opening.encodeToByteArray() + body
    }

    override fun toString(): String = "BrokenAnswer(${body.size} bytes, $ending)"
}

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

package com.davils.k3.transfer.internal.upload

import kotlinx.io.bytestring.ByteString

internal class BytesSource(private val bytes: ByteString) : SizedSource {
    override suspend fun size(): Long = bytes.size.toLong()

    override suspend fun read(range: LongRange): ByteString =
        bytes.substring(startIndex = range.first.toInt(), endIndex = (range.last + 1).toInt())
}

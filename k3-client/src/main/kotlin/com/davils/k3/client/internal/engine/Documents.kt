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

package com.davils.k3.client.internal.engine

import com.davils.k3.client.internal.execution.Codec
import com.davils.k3.client.internal.execution.Content
import com.davils.k3.core.checksum.ContentMd5
import kotlinx.io.bytestring.ByteString
import kotlinx.serialization.SerializationStrategy

internal object Documents {
    const val XML: String = "application/xml"

    const val JSON: String = "application/json"

    fun <T> xml(serializer: SerializationStrategy<T>, value: T): Document = of(Codec.encode(serializer, value), XML)

    fun of(bytes: ByteString, mediaType: String): Document =
        Document(headers = mapOf(ContentMd5.HEADER to ContentMd5.of(bytes)), content = Content.Bytes(bytes, mediaType))
}

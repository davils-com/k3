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

package com.davils.k3.client.internal.settings

import com.davils.k3.client.internal.engine.Documents
import com.davils.k3.client.internal.execution.Answer
import com.davils.k3.client.internal.execution.Codec
import com.davils.k3.core.failure.Failure
import com.davils.kore.core.outcome.Outcome
import kotlinx.io.bytestring.ByteString
import kotlinx.serialization.KSerializer

internal class XmlDocument<T>(private val serializer: KSerializer<T>) : DocumentCodec<T> {
    override val mediaType: String get() = Documents.XML

    override fun encode(value: T): ByteString = Codec.encode(serializer, value)

    override fun decode(answer: Answer): Outcome<T, Failure> = Codec.decode(serializer, answer)

    override fun toString(): String = "XmlDocument(${serializer.descriptor.serialName})"
}

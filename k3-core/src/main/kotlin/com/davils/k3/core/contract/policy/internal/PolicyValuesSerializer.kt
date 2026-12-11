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

package com.davils.k3.core.contract.policy.internal

import kotlinx.serialization.KSerializer
import kotlinx.serialization.SerializationException
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonDecoder
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonPrimitive

internal const val JSON_ONLY: String = "A bucket policy is read from JSON only"

internal object PolicyValuesSerializer : KSerializer<List<String>> {
    private val list: KSerializer<List<String>> = ListSerializer(String.serializer())

    override val descriptor: SerialDescriptor = list.descriptor

    override fun serialize(encoder: Encoder, value: List<String>) {
        val single = value.singleOrNull() ?: return encoder.encodeSerializableValue(list, value)
        encoder.encodeString(single)
    }

    override fun deserialize(decoder: Decoder): List<String> {
        val json = decoder as? JsonDecoder ?: throw SerializationException(JSON_ONLY)
        val element = json.decodeJsonElement()
        val items = (element as? JsonArray)?.toList() ?: listOf(element)
        return items.map(::textOf)
    }

    private fun textOf(element: JsonElement): String {
        val primitive = element as? JsonPrimitive
        return primitive?.takeIf { present -> present.isString }?.content
            ?: throw SerializationException("A policy value is a string or a list of strings")
    }
}

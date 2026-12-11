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

import com.davils.k3.core.contract.policy.PolicyPrincipal
import kotlinx.serialization.KSerializer
import kotlinx.serialization.SerializationException
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.JsonDecoder
import kotlinx.serialization.json.JsonPrimitive

private const val EVERYONE: String = "*"

internal object PolicyPrincipalSerializer : KSerializer<PolicyPrincipal> {
    private val named: KSerializer<PolicyPrincipal.Named> = PolicyPrincipal.Named.serializer()

    override val descriptor: SerialDescriptor = named.descriptor

    override fun serialize(encoder: Encoder, value: PolicyPrincipal) {
        val principal = value as? PolicyPrincipal.Named ?: return encoder.encodeString(EVERYONE)
        encoder.encodeSerializableValue(named, principal)
    }

    override fun deserialize(decoder: Decoder): PolicyPrincipal {
        val json = decoder as? JsonDecoder ?: throw SerializationException(JSON_ONLY)
        val element = json.decodeJsonElement()
        val isEveryone = element is JsonPrimitive && element.isString && element.content == EVERYONE
        return PolicyPrincipal.Everyone.takeIf { isEveryone } ?: json.json.decodeFromJsonElement(named, element)
    }
}

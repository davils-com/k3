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

@file:OptIn(DavilsInternal::class)

package com.davils.k3.client.internal.execution

import com.davils.k3.core.contract.error.ErrorBody
import com.davils.k3.core.failure.Failure
import com.davils.k3.core.xml.S3Xml
import com.davils.kore.core.annotation.DavilsInternal
import com.davils.kore.core.outcome.Outcome
import com.davils.kxml.core.XmlParseResult
import com.davils.kxml.core.node.XmlNode
import com.davils.kxml.serialization.XmlDecoding
import kotlinx.io.bytestring.ByteString
import kotlinx.io.bytestring.decodeToString
import kotlinx.io.bytestring.encodeToByteString
import kotlinx.io.bytestring.isEmpty
import kotlinx.serialization.DeserializationStrategy
import kotlinx.serialization.SerializationStrategy

private const val ERROR: String = "Error"
private const val NO_DOCUMENT: String = "the answer is no well-formed XML document"
private const val UNREADABLE: String = "the answer does not have the expected form"

internal object Codec {
    fun <T> encode(serializer: SerializationStrategy<T>, value: T): ByteString =
        S3Xml.format.encodeToString(serializer, value).encodeToByteString()

    fun <T> decode(deserializer: DeserializationStrategy<T>, answer: Answer): Outcome<T, Failure> {
        val root = rootOf(answer.content) ?: return Outcome.Failure(Failure.Malformed(NO_DOCUMENT))
        val refusal = Faults.serviceOf(errorOf(root), answer).takeIf { root.name.local == ERROR }
        return refusal?.let { found -> Outcome.Failure(found) } ?: decoded(deserializer, root)
    }

    fun <T> decode(deserializer: DeserializationStrategy<T>, bytes: ByteString): Outcome<T, Failure> {
        val root = rootOf(bytes) ?: return Outcome.Failure(Failure.Malformed(NO_DOCUMENT))
        return decoded(deserializer, root)
    }

    private fun <T> decoded(deserializer: DeserializationStrategy<T>, root: XmlNode.Element): Outcome<T, Failure> =
        when (val decoding = S3Xml.format.decodeOrFailure(deserializer, root)) {
            is XmlDecoding.Decoded -> Outcome.Success(decoding.value)
            is XmlDecoding.Failed -> Outcome.Failure(Failure.Malformed(UNREADABLE))
        }

    fun refusalOf(answer: Answer): Failure.Service {
        val root = rootOf(answer.content)?.takeIf { element -> element.name.local == ERROR }
        return Faults.serviceOf(root?.let(::errorOf), answer)
    }

    private fun errorOf(root: XmlNode.Element): ErrorBody? {
        val decoding = S3Xml.format.decodeOrFailure(ErrorBody.serializer(), root)
        return (decoding as? XmlDecoding.Decoded)?.value
    }

    fun rootOf(bytes: ByteString): XmlNode.Element? {
        if (bytes.isEmpty()) return null
        val parsed = S3Xml.format.configuration.xml
            .parse(bytes.decodeToString())
        val document = (parsed as? XmlParseResult.Parsed)?.document
        return document?.root
    }
}

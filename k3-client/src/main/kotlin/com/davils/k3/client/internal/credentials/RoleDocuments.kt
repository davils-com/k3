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

package com.davils.k3.client.internal.credentials

import com.davils.k3.auth.credentials.Credentials
import com.davils.k3.client.internal.execution.Codec
import com.davils.kxml.core.node.XmlNode
import kotlinx.io.bytestring.ByteString

internal object RoleDocuments {
    private const val RESPONSE: String = "Response"
    private const val RESULT: String = "Result"
    private const val ISSUED_ELEMENT: String = "Credentials"

    fun credentialsOf(bytes: ByteString, action: String): Credentials? {
        val root = Codec.rootOf(bytes)?.takeIf { element -> element.name.local == action + RESPONSE }
        val result = root?.let { element -> childOf(element, action + RESULT) }
        val issued = result?.let { element -> childOf(element, ISSUED_ELEMENT) } ?: return null
        return Issued.credentialsOf(
            accessKeyId = textOf(issued, "AccessKeyId"),
            secretAccessKey = textOf(issued, "SecretAccessKey"),
            token = textOf(issued, "SessionToken"),
            expiration = textOf(issued, "Expiration"),
        )
    }

    private fun childOf(element: XmlNode.Element, name: String): XmlNode.Element? =
        element.elements.firstOrNull { child -> child.name.local == name }

    private fun textOf(element: XmlNode.Element, name: String): String? {
        val child = childOf(element, name) ?: return null
        return child.text.trim()
    }
}

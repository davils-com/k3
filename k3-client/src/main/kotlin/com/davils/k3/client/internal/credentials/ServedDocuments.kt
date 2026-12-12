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
import com.davils.k3.core.failure.Failure
import com.davils.kore.core.outcome.Outcome
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

internal object ServedDocuments {
    private const val SUCCESS: String = "Success"

    fun credentialsOf(text: String, source: String): Outcome<Credentials, Failure.Credentials> {
        val document = runCatching { Json.parseToJsonElement(text) }.getOrNull() as? JsonObject
        val isSuccess = document != null && textOf(document, "Code").let { code -> code == null || code == SUCCESS }
        val served = document?.takeIf { isSuccess }
        val credentials = served?.let { found ->
            Issued.credentialsOf(
                accessKeyId = textOf(found, "AccessKeyId"),
                secretAccessKey = textOf(found, "SecretAccessKey"),
                token = textOf(found, "Token"),
                expiration = textOf(found, "Expiration"),
            )
        }
        val failure = Failure.Credentials("$source served no usable credentials")
        return credentials?.let { found -> Outcome.Success(found) } ?: Outcome.Failure(failure)
    }

    private fun textOf(document: JsonObject, name: String): String? {
        val value = document[name] as? JsonPrimitive
        return value?.takeIf(JsonPrimitive::isString)?.content
    }
}

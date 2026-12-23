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

package com.davils.k3.auth.post.internal

import com.davils.k3.auth.post.PostCondition
import com.davils.k3.auth.post.PostPolicy
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

private const val STARTS_WITH: String = "starts-with"
private const val CONTENT_LENGTH: String = "content-length-range"
private const val FIELD_PREFIX: String = "$"

internal object PolicyDocument {
    fun of(policy: PostPolicy, authentication: Map<String, String>): String {
        val signed = authentication.map { (field, value) -> PostCondition.Exactly(field, value) }
        val conditions = (policy.conditions + signed).map(::elementOf)
        val document = JsonObject(
            mapOf(
                "expiration" to JsonPrimitive(policy.expiration.toString()),
                "conditions" to JsonArray(conditions),
            ),
        )
        return document.toString()
    }

    private fun elementOf(condition: PostCondition): JsonElement = when (condition) {
        is PostCondition.Exactly -> {
            JsonObject(mapOf(condition.field to JsonPrimitive(condition.value)))
        }

        is PostCondition.StartsWith -> {
            JsonArray(listOf(STARTS_WITH, FIELD_PREFIX + condition.field, condition.prefix).map(::JsonPrimitive))
        }

        is PostCondition.ContentLength -> {
            val bounds = listOf(condition.minimum, condition.maximum).map(::JsonPrimitive)
            JsonArray(listOf(JsonPrimitive(CONTENT_LENGTH)) + bounds)
        }
    }
}

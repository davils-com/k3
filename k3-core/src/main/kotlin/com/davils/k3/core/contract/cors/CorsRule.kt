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

package com.davils.k3.core.contract.cors

import com.davils.k3.core.contract.internal.Descriptions
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * The `CORSRule` element of S3 for the CORS configuration of a bucket.
 *
 * @property id the `ID` element, or `null` if absent.
 * @property allowedHeaders the `AllowedHeader` elements.
 * @property allowedMethods the `AllowedMethod` elements.
 * @property allowedOrigins the `AllowedOrigin` elements.
 * @property exposeHeaders the `ExposeHeader` elements.
 * @property maxAgeSeconds the `MaxAgeSeconds` element, or `null` if absent.
 * @since 1.0.0
 */
@Serializable
@SerialName("CORSRule")
public class CorsRule(
    @SerialName("ID")
    public val id: String? = null,
    @SerialName("AllowedHeader")
    public val allowedHeaders: List<String> = emptyList(),
    @SerialName("AllowedMethod")
    public val allowedMethods: List<String> = emptyList(),
    @SerialName("AllowedOrigin")
    public val allowedOrigins: List<String> = emptyList(),
    @SerialName("ExposeHeader")
    public val exposeHeaders: List<String> = emptyList(),
    public val maxAgeSeconds: Int? = null,
) {
    private val identity: List<Any?>
        get() = listOf(
            id,
            allowedHeaders,
            allowedMethods,
            allowedOrigins,
            exposeHeaders,
            maxAgeSeconds,
        )

    override fun equals(other: Any?): Boolean = other is CorsRule && other.identity == identity

    override fun hashCode(): Int = identity.hashCode()

    override fun toString(): String = Descriptions.describe(
        name = "CorsRule",
        parts = listOf(
            "id" to id,
            "allowedHeaders" to allowedHeaders,
            "allowedMethods" to allowedMethods,
            "allowedOrigins" to allowedOrigins,
            "exposeHeaders" to exposeHeaders,
            "maxAgeSeconds" to maxAgeSeconds,
        ),
    )
}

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

package com.davils.k3.core.contract.website

import com.davils.k3.core.contract.internal.Descriptions
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * The `Condition` element of S3 for the website configuration of a bucket.
 *
 * @property httpErrorCodeReturnedEquals the `HttpErrorCodeReturnedEquals` element, or `null` if absent.
 * @property keyPrefixEquals the `KeyPrefixEquals` element, or `null` if absent.
 * @since 1.0.0
 */
@Serializable
@SerialName("Condition")
public class RoutingCondition(
    public val httpErrorCodeReturnedEquals: String? = null,
    public val keyPrefixEquals: String? = null,
) {
    private val identity: List<Any?> get() = listOf(httpErrorCodeReturnedEquals, keyPrefixEquals)

    override fun equals(other: Any?): Boolean = other is RoutingCondition && other.identity == identity

    override fun hashCode(): Int = identity.hashCode()

    override fun toString(): String = Descriptions.describe(
        name = "RoutingCondition",
        parts = listOf(
            "httpErrorCodeReturnedEquals" to httpErrorCodeReturnedEquals,
            "keyPrefixEquals" to keyPrefixEquals,
        ),
    )
}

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
 * The `Redirect` element of S3 for the website configuration of a bucket.
 *
 * @property hostName the `HostName` element, or `null` if absent.
 * @property httpRedirectCode the `HttpRedirectCode` element, or `null` if absent.
 * @property protocol the `Protocol` element, or `null` if absent.
 * @property replaceKeyPrefixWith the `ReplaceKeyPrefixWith` element, or `null` if absent.
 * @property replaceKeyWith the `ReplaceKeyWith` element, or `null` if absent.
 * @since 1.0.0
 */
@Serializable
@SerialName("Redirect")
public class Redirect(
    public val hostName: String? = null,
    public val httpRedirectCode: String? = null,
    public val protocol: String? = null,
    public val replaceKeyPrefixWith: String? = null,
    public val replaceKeyWith: String? = null,
) {
    private val identity: List<Any?>
        get() = listOf(
            hostName,
            httpRedirectCode,
            protocol,
            replaceKeyPrefixWith,
            replaceKeyWith,
        )

    override fun equals(other: Any?): Boolean = other is Redirect && other.identity == identity

    override fun hashCode(): Int = identity.hashCode()

    override fun toString(): String = Descriptions.describe(
        name = "Redirect",
        parts = listOf(
            "hostName" to hostName,
            "httpRedirectCode" to httpRedirectCode,
            "protocol" to protocol,
            "replaceKeyPrefixWith" to replaceKeyPrefixWith,
            "replaceKeyWith" to replaceKeyWith,
        ),
    )
}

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

package com.davils.k3.auth.signing

import com.davils.k3.auth.request.Method
import kotlin.time.Instant

/**
 * A request anyone holding it can send until it expires. Its URL carries the signature and is therefore a bearer
 * credential: `toString` shows neither the URL nor the headers.
 *
 * @property method the method the request must use.
 * @property url the URL with the signature in its query.
 * @property headers the headers the request must send, as they were signed.
 * @property expiresAt when S3 stops accepting the request.
 * @since 1.0.0
 */
public class PresignedRequest internal constructor(
    public val method: Method,
    public val url: String,
    public val headers: Map<String, String>,
    public val expiresAt: Instant,
) {
    private val identity: List<Any> get() = listOf(method, url, headers, expiresAt)

    override fun equals(other: Any?): Boolean = other is PresignedRequest && other.identity == identity

    override fun hashCode(): Int = identity.hashCode()

    override fun toString(): String =
        "PresignedRequest(${method.wireName}, expiresAt=$expiresAt, headers=${headers.keys})"
}

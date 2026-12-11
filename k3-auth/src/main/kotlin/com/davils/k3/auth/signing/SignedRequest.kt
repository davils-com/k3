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

import com.davils.k3.auth.request.HttpRequest

/**
 * A request with its signature.
 *
 * @property request the request with the headers of the signature.
 * @property signature the signature in hex, which seeds the signatures of the chunks.
 * @property chunks the signer of the chunks of a streaming body, or `null` if the body is not streamed.
 * @since 1.0.0
 */
public class SignedRequest internal constructor(
    public val request: HttpRequest,
    public val signature: String,
    public val chunks: ChunkSigner?,
) {
    private val identity: List<Any?> get() = listOf(request, signature, chunks)

    override fun equals(other: Any?): Boolean = other is SignedRequest && other.identity == identity

    override fun hashCode(): Int = identity.hashCode()

    override fun toString(): String = "SignedRequest($request, chunked=${chunks != null})"
}

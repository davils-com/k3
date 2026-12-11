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

package com.davils.k3.auth.signing.internal

import com.davils.k3.auth.credentials.Credentials
import com.davils.k3.auth.request.HttpRequest

internal object Essentials {
    const val HOST: String = "host"
    const val DATE: String = "x-amz-date"
    const val CONTENT_HASH: String = "x-amz-content-sha256"
    const val SESSION_HEADER: String = "x-amz-security-token"
    const val AUTHORIZATION: String = "authorization"
    const val TERMINATOR: String = "aws4_request"
    const val EMPTY_HASH: String = "e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855"

    fun of(
        request: HttpRequest,
        credentials: Credentials,
        timestamp: String,
        payloadHash: String,
    ): Map<String, String> =
        mapOf(HOST to request.target.authority, DATE to timestamp, CONTENT_HASH to payloadHash) + tokenOf(credentials)

    fun tokenOf(credentials: Credentials): Map<String, String> {
        val token = credentials.sessionToken ?: return emptyMap()
        return mapOf(SESSION_HEADER to token.reveal { characters -> String(characters) })
    }
}

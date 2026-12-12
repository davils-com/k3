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

package com.davils.k3.client.lambda

import com.davils.k3.client.internal.Descriptions
import com.davils.k3.client.objects.Body
import com.davils.k3.core.model.Metadata
import com.davils.krypt.core.SecretText
import kotlinx.io.bytestring.ByteString

/**
 * What an S3 Object Lambda function answers to the `GetObject` it was called for.
 *
 * @property route the output route of the event, which names the endpoint of the answer; letters, digits and
 *   hyphens only, at most 63.
 * @property token the output token of the event; it never appears in [toString].
 * @property body the object to return.
 * @property status the HTTP status to return, from 100 to 599.
 * @property errorCode the error code to return with a failing status, or `null`.
 * @property errorMessage the message to return with a failing status, or `null`.
 * @property metadata the user metadata to return.
 * @throws IllegalArgumentException if [route], [status], [errorCode] or [errorMessage] is out of range.
 * @since 1.0.0
 */
public class LambdaResponse(
    public val route: String,
    public val token: SecretText,
    public val body: Body = Body.Bytes(ByteString()),
    public val status: Int = OK,
    public val errorCode: String? = null,
    public val errorMessage: String? = null,
    public val metadata: Metadata = Metadata.None,
) {
    init {
        require(routePattern.matches(route)) { "A route has 1 to 63 letters, digits and hyphens" }
        require(status in STATUSES) { "A response answers with an HTTP status" }
        require(errorCode?.let(::isHeaderValue) != false) { "An error code is a visible text" }
        require(errorMessage?.let(::isHeaderValue) != false) { "An error message is a visible text" }
    }

    override fun toString(): String = Descriptions.describe("LambdaResponse", "route" to route, "status" to status)

    /**
     * The defaults of a response.
     *
     * @since 1.0.0
     */
    public companion object {
        /**
         * The status of a response that returns the object.
         *
         * @since 1.0.0
         */
        public const val OK: Int = 200

        private const val MAX_HEADER: Int = 2_048
        private val STATUSES: IntRange = 100..599
        private val routePattern: Regex = Regex("[A-Za-z0-9][A-Za-z0-9-]{0,62}")

        private fun isHeaderValue(text: String): Boolean =
            text.isNotBlank() && text.length <= MAX_HEADER && text.none(Char::isISOControl)
    }
}

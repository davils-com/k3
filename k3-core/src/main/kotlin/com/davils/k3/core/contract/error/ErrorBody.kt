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

package com.davils.k3.core.contract.error

import com.davils.k3.core.contract.internal.Descriptions
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * The `Error` element of S3 for an error response.
 *
 * @property code the `Code` element, or `null` if absent.
 * @property message the `Message` element, or `null` if absent.
 * @property resource the `Resource` element, or `null` if absent.
 * @property requestId the `RequestId` element, or `null` if absent.
 * @property hostId the `HostId` element, or `null` if absent.
 * @property region the `Region` element, or `null` if absent.
 * @property endpoint the `Endpoint` element, or `null` if absent.
 * @property bucket the `BucketName` element, or `null` if absent.
 * @since 1.0.0
 */
@Serializable
@SerialName("Error")
public class ErrorBody(
    public val code: String? = null,
    public val message: String? = null,
    public val resource: String? = null,
    public val requestId: String? = null,
    public val hostId: String? = null,
    public val region: String? = null,
    public val endpoint: String? = null,
    @SerialName("BucketName")
    public val bucket: String? = null,
) {
    private val identity: List<Any?>
        get() = listOf(
            code,
            message,
            resource,
            requestId,
            hostId,
            region,
            endpoint,
            bucket,
        )

    override fun equals(other: Any?): Boolean = other is ErrorBody && other.identity == identity

    override fun hashCode(): Int = identity.hashCode()

    override fun toString(): String = Descriptions.describe(
        name = "ErrorBody",
        parts = listOf(
            "code" to code,
            "message" to message,
            "resource" to resource,
            "requestId" to requestId,
            "hostId" to hostId,
            "region" to region,
            "endpoint" to endpoint,
            "bucket" to bucket,
        ),
    )
}

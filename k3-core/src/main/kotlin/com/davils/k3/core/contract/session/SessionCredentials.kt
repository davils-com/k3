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

package com.davils.k3.core.contract.session

import com.davils.k3.core.contract.internal.Descriptions
import com.davils.k3.core.contract.internal.InstantSerializer
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlin.time.Instant

/**
 * The `Credentials` element of S3 for the sessions of directory buckets. The secrets it carries are never shown by
 * `toString`.
 *
 * @property sessionToken the `SessionToken` element; a secret that `toString` never shows.
 * @property secretAccessKey the `SecretAccessKey` element; a secret that `toString` never shows.
 * @property accessKeyId the `AccessKeyId` element.
 * @property expiration the `Expiration` element.
 * @since 1.0.0
 */
@Serializable
@SerialName("Credentials")
public class SessionCredentials(
    public val sessionToken: String,
    public val secretAccessKey: String,
    public val accessKeyId: String,
    @Serializable(with = InstantSerializer::class)
    public val expiration: Instant,
) {
    private val identity: List<Any?> get() = listOf(sessionToken, secretAccessKey, accessKeyId, expiration)

    override fun equals(other: Any?): Boolean = other is SessionCredentials && other.identity == identity

    override fun hashCode(): Int = identity.hashCode()

    override fun toString(): String = Descriptions.describe(
        name = "SessionCredentials",
        parts = listOf(
            "sessionToken" to Descriptions.REDACTED,
            "secretAccessKey" to Descriptions.REDACTED,
            "accessKeyId" to accessKeyId,
            "expiration" to expiration,
        ),
    )
}

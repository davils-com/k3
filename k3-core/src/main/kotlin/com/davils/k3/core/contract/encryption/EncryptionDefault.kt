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

package com.davils.k3.core.contract.encryption

import com.davils.k3.core.contract.internal.Descriptions
import com.davils.k3.core.model.EncryptionAlgorithm
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * The `ApplyServerSideEncryptionByDefault` element of S3 for the default encryption of a bucket.
 *
 * @property sseAlgorithm the `SSEAlgorithm` element.
 * @property kmsMasterKeyId the `KMSMasterKeyID` element, or `null` if absent.
 * @since 1.0.0
 */
@Serializable
@SerialName("ApplyServerSideEncryptionByDefault")
public class EncryptionDefault(
    @SerialName("SSEAlgorithm")
    public val sseAlgorithm: EncryptionAlgorithm,
    @SerialName("KMSMasterKeyID")
    public val kmsMasterKeyId: String? = null,
) {
    private val identity: List<Any?> get() = listOf(sseAlgorithm, kmsMasterKeyId)

    override fun equals(other: Any?): Boolean = other is EncryptionDefault && other.identity == identity

    override fun hashCode(): Int = identity.hashCode()

    override fun toString(): String = Descriptions.describe(
        name = "EncryptionDefault",
        parts = listOf(
            "sseAlgorithm" to sseAlgorithm,
            "kmsMasterKeyId" to kmsMasterKeyId,
        ),
    )
}

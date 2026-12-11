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

package com.davils.k3.core.contract.versioning

import com.davils.k3.core.contract.internal.Descriptions
import com.davils.k3.core.model.VersioningStatus
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * The `VersioningConfiguration` element of S3 for the versioning of a bucket.
 *
 * @property status the `Status` element, or `null` if absent.
 * @property mfaDelete the `MfaDelete` element, or `null` if absent.
 * @since 1.0.0
 */
@Serializable
@SerialName("VersioningConfiguration")
public class VersioningConfiguration(
    public val status: VersioningStatus? = null,
    @SerialName("MfaDelete")
    public val mfaDelete: String? = null,
) {
    private val identity: List<Any?> get() = listOf(status, mfaDelete)

    override fun equals(other: Any?): Boolean = other is VersioningConfiguration && other.identity == identity

    override fun hashCode(): Int = identity.hashCode()

    override fun toString(): String = Descriptions.describe(
        name = "VersioningConfiguration",
        parts = listOf(
            "status" to status,
            "mfaDelete" to mfaDelete,
        ),
    )
}

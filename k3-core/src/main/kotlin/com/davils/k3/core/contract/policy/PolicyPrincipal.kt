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

package com.davils.k3.core.contract.policy

import com.davils.k3.core.contract.internal.Descriptions
import com.davils.k3.core.contract.policy.internal.PolicyPrincipalSerializer
import com.davils.k3.core.contract.policy.internal.PolicyValuesSerializer
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * The `Principal` of a statement of a bucket policy: whom the statement applies to.
 *
 * @since 1.0.0
 */
@Serializable(with = PolicyPrincipalSerializer::class)
public sealed interface PolicyPrincipal {
    /**
     * Everyone, `"*"`, signed or anonymous.
     *
     * @since 1.0.0
     */
    public data object Everyone : PolicyPrincipal

    /**
     * Principals named by kind.
     *
     * @property accounts the `AWS` principals: accounts, users and roles by ARN or account id.
     * @property services the `Service` principals, such as `logging.s3.amazonaws.com`.
     * @property federated the `Federated` principals: identity providers.
     * @property canonicalUsers the `CanonicalUser` principals.
     * @since 1.0.0
     */
    @Serializable
    public class Named(
        @SerialName("AWS")
        @Serializable(with = PolicyValuesSerializer::class)
        public val accounts: List<String> = emptyList(),
        @SerialName("Service")
        @Serializable(with = PolicyValuesSerializer::class)
        public val services: List<String> = emptyList(),
        @SerialName("Federated")
        @Serializable(with = PolicyValuesSerializer::class)
        public val federated: List<String> = emptyList(),
        @SerialName("CanonicalUser")
        @Serializable(with = PolicyValuesSerializer::class)
        public val canonicalUsers: List<String> = emptyList(),
    ) : PolicyPrincipal {
        private val identity: List<Any?> get() = listOf(accounts, services, federated, canonicalUsers)

        override fun equals(other: Any?): Boolean = other is Named && other.identity == identity

        override fun hashCode(): Int = identity.hashCode()

        override fun toString(): String = Descriptions.describe(
            name = "Named",
            parts = listOf(
                "accounts" to accounts,
                "services" to services,
                "federated" to federated,
                "canonicalUsers" to canonicalUsers,
            ),
        )
    }
}

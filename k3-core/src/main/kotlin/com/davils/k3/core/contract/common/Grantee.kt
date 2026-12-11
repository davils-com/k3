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

package com.davils.k3.core.contract.common

import com.davils.k3.core.contract.internal.Descriptions
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * The `Grantee` element of S3: whom an access control list grants a permission. S3 tells the kinds apart by the
 * `xsi:type` attribute.
 *
 * @since 1.0.0
 */
@Serializable
@SerialName("Grantee")
public sealed interface Grantee {
    /**
     * An account named by its canonical user id, `xsi:type="CanonicalUser"`.
     *
     * @property id the `ID` element.
     * @property displayName the `DisplayName` element, or `null` if absent.
     * @since 1.0.0
     */
    @Serializable
    @SerialName("CanonicalUser")
    public class CanonicalUser(
        @SerialName("ID")
        public val id: String,
        public val displayName: String? = null,
    ) : Grantee {
        private val identity: List<Any?> get() = listOf(id, displayName)

        override fun equals(other: Any?): Boolean = other is CanonicalUser && other.identity == identity

        override fun hashCode(): Int = identity.hashCode()

        override fun toString(): String = Descriptions.describe(
            name = "CanonicalUser",
            parts = listOf("id" to id, "displayName" to displayName),
        )
    }

    /**
     * An account named by the email address of its owner, `xsi:type="AmazonCustomerByEmail"`.
     *
     * @property emailAddress the `EmailAddress` element.
     * @since 1.0.0
     */
    @Serializable
    @SerialName("AmazonCustomerByEmail")
    public class Email(public val emailAddress: String) : Grantee {
        private val identity: List<Any?> get() = listOf(emailAddress)

        override fun equals(other: Any?): Boolean = other is Email && other.identity == identity

        override fun hashCode(): Int = identity.hashCode()

        override fun toString(): String = Descriptions.describe(
            name = "Email",
            parts = listOf("emailAddress" to Descriptions.REDACTED),
        )
    }

    /**
     * A predefined group of AWS, `xsi:type="Group"`.
     *
     * @property uri the `URI` element, such as [ALL_USERS].
     * @since 1.0.0
     */
    @Serializable
    @SerialName("Group")
    public class Group(
        @SerialName("URI")
        public val uri: String,
    ) : Grantee {
        private val identity: List<Any?> get() = listOf(uri)

        override fun equals(other: Any?): Boolean = other is Group && other.identity == identity

        override fun hashCode(): Int = identity.hashCode()

        override fun toString(): String = Descriptions.describe(name = "Group", parts = listOf("uri" to uri))

        /**
         * The groups AWS defines.
         *
         * @since 1.0.0
         */
        public companion object {
            /**
             * Everyone, signed or anonymous.
             *
             * @since 1.0.0
             */
            public const val ALL_USERS: String = "http://acs.amazonaws.com/groups/global/AllUsers"

            /**
             * Every signed request of any AWS account.
             *
             * @since 1.0.0
             */
            public const val AUTHENTICATED_USERS: String = "http://acs.amazonaws.com/groups/global/AuthenticatedUsers"

            /**
             * The delivery of server access logs.
             *
             * @since 1.0.0
             */
            public const val LOG_DELIVERY: String = "http://acs.amazonaws.com/groups/s3/LogDelivery"
        }
    }
}

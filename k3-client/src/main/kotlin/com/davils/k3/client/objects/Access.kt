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

package com.davils.k3.client.objects

import com.davils.k3.core.contract.access.AccessControlPolicy

/**
 * The access to grant on an object: a canned list or a whole policy.
 *
 * @since 1.0.0
 */
public sealed interface Access {
    /**
     * A canned access control list.
     *
     * @property acl the list.
     * @since 1.0.0
     */
    public class Canned(public val acl: CannedAcl) : Access {
        override fun equals(other: Any?): Boolean = other is Canned && other.acl == acl

        override fun hashCode(): Int = acl.hashCode()

        override fun toString(): String = "Access.Canned($acl)"
    }

    /**
     * A whole access control policy, with the owner and every grant.
     *
     * @property policy the policy.
     * @since 1.0.0
     */
    public class Policy(public val policy: AccessControlPolicy) : Access {
        override fun equals(other: Any?): Boolean = other is Policy && other.policy == policy

        override fun hashCode(): Int = policy.hashCode()

        override fun toString(): String = "Access.Policy"
    }
}

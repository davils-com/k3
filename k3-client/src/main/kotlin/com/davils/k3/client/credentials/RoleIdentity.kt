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

package com.davils.k3.client.credentials

import com.davils.k3.auth.credentials.CredentialsProvider

/**
 * Who assumes a role: an identity with credentials of its own or a web identity with a token of an OpenID Connect
 * provider.
 *
 * @since 1.0.0
 */
public sealed interface RoleIdentity {
    /**
     * Credentials that sign `AssumeRole`.
     *
     * @property provider the credentials.
     * @since 1.0.0
     */
    public class Credentials(public val provider: CredentialsProvider) : RoleIdentity {
        override fun toString(): String = "RoleIdentity.Credentials"
    }

    /**
     * A token that `AssumeRoleWithWebIdentity` exchanges, without credentials of its own.
     *
     * @property source where the token comes from.
     * @since 1.0.0
     */
    public class WebIdentity(public val source: TokenSource) : RoleIdentity {
        override fun toString(): String = "RoleIdentity.WebIdentity"
    }
}

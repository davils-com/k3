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
import com.davils.k3.core.model.Permission
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * The `Grant` element of S3 for many documents.
 *
 * @property grantee the `Grantee` element, or `null` if absent.
 * @property permission the `Permission` element, or `null` if absent.
 * @since 1.0.0
 */
@Serializable
@SerialName("Grant")
public class Grant(
    public val grantee: Grantee? = null,
    public val permission: Permission? = null,
) {
    private val identity: List<Any?> get() = listOf(grantee, permission)

    override fun equals(other: Any?): Boolean = other is Grant && other.identity == identity

    override fun hashCode(): Int = identity.hashCode()

    override fun toString(): String = Descriptions.describe(
        name = "Grant",
        parts = listOf(
            "grantee" to grantee,
            "permission" to permission,
        ),
    )
}

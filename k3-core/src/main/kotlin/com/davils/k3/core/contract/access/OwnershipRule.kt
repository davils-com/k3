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

package com.davils.k3.core.contract.access

import com.davils.k3.core.contract.internal.Descriptions
import com.davils.k3.core.model.ObjectOwnership
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * The `Rule` element of S3 for the access control of a bucket or object.
 *
 * @property objectOwnership the `ObjectOwnership` element.
 * @since 1.0.0
 */
@Serializable
@SerialName("Rule")
public class OwnershipRule(
    public val objectOwnership: ObjectOwnership,
) {
    private val identity: List<Any?> get() = listOf(objectOwnership)

    override fun equals(other: Any?): Boolean = other is OwnershipRule && other.identity == identity

    override fun hashCode(): Int = identity.hashCode()

    override fun toString(): String = Descriptions.describe(
        name = "OwnershipRule",
        parts = listOf(
            "objectOwnership" to objectOwnership,
        ),
    )
}

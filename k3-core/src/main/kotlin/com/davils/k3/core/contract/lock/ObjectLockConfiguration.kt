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

package com.davils.k3.core.contract.lock

import com.davils.k3.core.contract.internal.Descriptions
import com.davils.k3.core.model.RuleStatus
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * The `ObjectLockConfiguration` element of S3 for Object Lock.
 *
 * @property objectLockEnabled the `ObjectLockEnabled` element, or `null` if absent.
 * @property rule the `Rule` element, or `null` if absent.
 * @since 1.0.0
 */
@Serializable
@SerialName("ObjectLockConfiguration")
public class ObjectLockConfiguration(
    public val objectLockEnabled: RuleStatus? = null,
    public val rule: ObjectLockRule? = null,
) {
    private val identity: List<Any?> get() = listOf(objectLockEnabled, rule)

    override fun equals(other: Any?): Boolean = other is ObjectLockConfiguration && other.identity == identity

    override fun hashCode(): Int = identity.hashCode()

    override fun toString(): String = Descriptions.describe(
        name = "ObjectLockConfiguration",
        parts = listOf(
            "objectLockEnabled" to objectLockEnabled,
            "rule" to rule,
        ),
    )
}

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
import com.davils.k3.core.model.RuleStatus
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * The `Status` element of S3 for many documents.
 *
 * @property status the `Status` element.
 * @since 1.0.0
 */
@Serializable
@SerialName("Status")
public class Status(
    public val status: RuleStatus,
) {
    private val identity: List<Any?> get() = listOf(status)

    override fun equals(other: Any?): Boolean = other is Status && other.identity == identity

    override fun hashCode(): Int = identity.hashCode()

    override fun toString(): String = Descriptions.describe(
        name = "Status",
        parts = listOf(
            "status" to status,
        ),
    )
}

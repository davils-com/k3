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

package com.davils.k3.core.contract.select

import com.davils.k3.core.contract.internal.Descriptions
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * The `Progress` element of S3 for S3 Select.
 *
 * @property bytesScanned the `BytesScanned` element.
 * @property bytesProcessed the `BytesProcessed` element.
 * @property bytesReturned the `BytesReturned` element.
 * @since 1.0.0
 */
@Serializable
@SerialName("Progress")
public class SelectProgress(
    public val bytesScanned: Long,
    public val bytesProcessed: Long,
    public val bytesReturned: Long,
) {
    private val identity: List<Any?> get() = listOf(bytesScanned, bytesProcessed, bytesReturned)

    override fun equals(other: Any?): Boolean = other is SelectProgress && other.identity == identity

    override fun hashCode(): Int = identity.hashCode()

    override fun toString(): String = Descriptions.describe(
        name = "SelectProgress",
        parts = listOf(
            "bytesScanned" to bytesScanned,
            "bytesProcessed" to bytesProcessed,
            "bytesReturned" to bytesReturned,
        ),
    )
}

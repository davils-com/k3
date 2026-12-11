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

package com.davils.k3.core.contract.lifecycle

import com.davils.k3.core.contract.internal.Descriptions
import com.davils.k3.core.model.StorageClass
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * The `NoncurrentVersionTransition` element of S3 for the lifecycle configuration of a bucket.
 *
 * @property noncurrentDays the `NoncurrentDays` element, or `null` if absent.
 * @property newerNoncurrentVersions the `NewerNoncurrentVersions` element, or `null` if absent.
 * @property storageClass the `StorageClass` element.
 * @since 1.0.0
 */
@Serializable
@SerialName("NoncurrentVersionTransition")
public class NoncurrentVersionTransition(
    public val noncurrentDays: Int? = null,
    public val newerNoncurrentVersions: Int? = null,
    public val storageClass: StorageClass,
) {
    private val identity: List<Any?> get() = listOf(noncurrentDays, newerNoncurrentVersions, storageClass)

    override fun equals(other: Any?): Boolean = other is NoncurrentVersionTransition && other.identity == identity

    override fun hashCode(): Int = identity.hashCode()

    override fun toString(): String = Descriptions.describe(
        name = "NoncurrentVersionTransition",
        parts = listOf(
            "noncurrentDays" to noncurrentDays,
            "newerNoncurrentVersions" to newerNoncurrentVersions,
            "storageClass" to storageClass,
        ),
    )
}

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

package com.davils.k3.core.contract.delete

import com.davils.k3.core.contract.internal.Descriptions
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * The `Delete` element of S3 for the deletion of many objects at once.
 *
 * @property objects the `Object` elements.
 * @property isQuiet the `Quiet` element, or `null` if absent.
 * @since 1.0.0
 */
@Serializable
@SerialName("Delete")
public class DeleteRequest(
    @SerialName("Object")
    public val objects: List<ObjectIdentifier> = emptyList(),
    @SerialName("Quiet")
    public val isQuiet: Boolean? = null,
) {
    private val identity: List<Any?> get() = listOf(objects, isQuiet)

    override fun equals(other: Any?): Boolean = other is DeleteRequest && other.identity == identity

    override fun hashCode(): Int = identity.hashCode()

    override fun toString(): String = Descriptions.describe(
        name = "DeleteRequest",
        parts = listOf(
            "objects" to objects,
            "isQuiet" to isQuiet,
        ),
    )
}

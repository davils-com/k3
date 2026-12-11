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
 * The `And` element of S3 for many documents.
 *
 * @property prefix the `Prefix` element, or `null` if absent.
 * @property tags the `Tag` elements.
 * @property objectSizeGreaterThan the `ObjectSizeGreaterThan` element, or `null` if absent.
 * @property objectSizeLessThan the `ObjectSizeLessThan` element, or `null` if absent.
 * @property accessPointArn the `AccessPointArn` element, or `null` if absent.
 * @since 1.0.0
 */
@Serializable
@SerialName("And")
public class RuleFilterAnd(
    public val prefix: String? = null,
    @SerialName("Tag")
    public val tags: List<Tag> = emptyList(),
    public val objectSizeGreaterThan: Long? = null,
    public val objectSizeLessThan: Long? = null,
    public val accessPointArn: String? = null,
) {
    private val identity: List<Any?>
        get() = listOf(
            prefix,
            tags,
            objectSizeGreaterThan,
            objectSizeLessThan,
            accessPointArn,
        )

    override fun equals(other: Any?): Boolean = other is RuleFilterAnd && other.identity == identity

    override fun hashCode(): Int = identity.hashCode()

    override fun toString(): String = Descriptions.describe(
        name = "RuleFilterAnd",
        parts = listOf(
            "prefix" to prefix,
            "tags" to tags,
            "objectSizeGreaterThan" to objectSizeGreaterThan,
            "objectSizeLessThan" to objectSizeLessThan,
            "accessPointArn" to accessPointArn,
        ),
    )
}

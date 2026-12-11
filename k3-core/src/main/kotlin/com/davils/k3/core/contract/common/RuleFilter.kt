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
 * The `Filter` element of S3 for many documents.
 *
 * @property prefix the `Prefix` element, or `null` if absent.
 * @property tag the `Tag` element, or `null` if absent.
 * @property objectSizeGreaterThan the `ObjectSizeGreaterThan` element, or `null` if absent.
 * @property objectSizeLessThan the `ObjectSizeLessThan` element, or `null` if absent.
 * @property accessPointArn the `AccessPointArn` element, or `null` if absent.
 * @property and the `And` element, or `null` if absent.
 * @since 1.0.0
 */
@Serializable
@SerialName("Filter")
public class RuleFilter(
    public val prefix: String? = null,
    public val tag: Tag? = null,
    public val objectSizeGreaterThan: Long? = null,
    public val objectSizeLessThan: Long? = null,
    public val accessPointArn: String? = null,
    public val and: RuleFilterAnd? = null,
) {
    private val identity: List<Any?>
        get() = listOf(
            prefix,
            tag,
            objectSizeGreaterThan,
            objectSizeLessThan,
            accessPointArn,
            and,
        )

    override fun equals(other: Any?): Boolean = other is RuleFilter && other.identity == identity

    override fun hashCode(): Int = identity.hashCode()

    override fun toString(): String = Descriptions.describe(
        name = "RuleFilter",
        parts = listOf(
            "prefix" to prefix,
            "tag" to tag,
            "objectSizeGreaterThan" to objectSizeGreaterThan,
            "objectSizeLessThan" to objectSizeLessThan,
            "accessPointArn" to accessPointArn,
            "and" to and,
        ),
    )
}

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

package com.davils.k3.core.contract.logging

import com.davils.k3.core.contract.common.Grant
import com.davils.k3.core.contract.internal.Descriptions
import com.davils.kxml.serialization.annotation.XmlWrapped
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * The `LoggingEnabled` element of S3 for the access logging of a bucket.
 *
 * @property targetBucket the `TargetBucket` element.
 * @property targetPrefix the `TargetPrefix` element.
 * @property targetGrants the `Grant` elements inside the `TargetGrants` element.
 * @since 1.0.0
 */
@Serializable
@SerialName("LoggingEnabled")
public class LoggingEnabled(
    public val targetBucket: String,
    public val targetPrefix: String,
    @XmlWrapped("Grant")
    public val targetGrants: List<Grant> = emptyList(),
) {
    private val identity: List<Any?> get() = listOf(targetBucket, targetPrefix, targetGrants)

    override fun equals(other: Any?): Boolean = other is LoggingEnabled && other.identity == identity

    override fun hashCode(): Int = identity.hashCode()

    override fun toString(): String = Descriptions.describe(
        name = "LoggingEnabled",
        parts = listOf(
            "targetBucket" to targetBucket,
            "targetPrefix" to targetPrefix,
            "targetGrants" to targetGrants,
        ),
    )
}

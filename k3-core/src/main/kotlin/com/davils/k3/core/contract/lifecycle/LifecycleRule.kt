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

import com.davils.k3.core.contract.common.RuleFilter
import com.davils.k3.core.contract.internal.Descriptions
import com.davils.k3.core.model.RuleStatus
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * The `Rule` element of S3 for the lifecycle configuration of a bucket.
 *
 * @property id the `ID` element, or `null` if absent.
 * @property prefix the `Prefix` element, or `null` if absent.
 * @property filter the `Filter` element, or `null` if absent.
 * @property status the `Status` element.
 * @property expiration the `Expiration` element, or `null` if absent.
 * @property transitions the `Transition` elements.
 * @property noncurrentVersionTransitions the `NoncurrentVersionTransition` elements.
 * @property noncurrentVersionExpiration the `NoncurrentVersionExpiration` element, or `null` if absent.
 * @property abortIncompleteMultipartUpload the `AbortIncompleteMultipartUpload` element, or `null` if absent.
 * @since 1.0.0
 */
@Serializable
@SerialName("Rule")
public class LifecycleRule(
    @SerialName("ID")
    public val id: String? = null,
    public val prefix: String? = null,
    public val filter: RuleFilter? = null,
    public val status: RuleStatus,
    public val expiration: Expiration? = null,
    @SerialName("Transition")
    public val transitions: List<Transition> = emptyList(),
    @SerialName("NoncurrentVersionTransition")
    public val noncurrentVersionTransitions: List<NoncurrentVersionTransition> = emptyList(),
    public val noncurrentVersionExpiration: NoncurrentVersionExpiration? = null,
    public val abortIncompleteMultipartUpload: AbortIncompleteMultipartUpload? = null,
) {
    private val identity: List<Any?>
        get() = listOf(
            id,
            prefix,
            filter,
            status,
            expiration,
            transitions,
            noncurrentVersionTransitions,
            noncurrentVersionExpiration,
            abortIncompleteMultipartUpload,
        )

    override fun equals(other: Any?): Boolean = other is LifecycleRule && other.identity == identity

    override fun hashCode(): Int = identity.hashCode()

    override fun toString(): String = Descriptions.describe(
        name = "LifecycleRule",
        parts = listOf(
            "id" to id,
            "prefix" to prefix,
            "filter" to filter,
            "status" to status,
            "expiration" to expiration,
            "transitions" to transitions,
            "noncurrentVersionTransitions" to noncurrentVersionTransitions,
            "noncurrentVersionExpiration" to noncurrentVersionExpiration,
            "abortIncompleteMultipartUpload" to abortIncompleteMultipartUpload,
        ),
    )
}

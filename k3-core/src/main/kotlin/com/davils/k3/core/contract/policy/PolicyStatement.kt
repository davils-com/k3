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

package com.davils.k3.core.contract.policy

import com.davils.k3.core.contract.internal.Descriptions
import com.davils.k3.core.contract.policy.internal.PolicyValuesSerializer
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * A `Statement` of a bucket policy.
 *
 * @property effect the `Effect`.
 * @property sid the `Sid`, or `null` if absent.
 * @property principal the `Principal`, or `null` if absent.
 * @property notPrincipal the `NotPrincipal`, or `null` if absent.
 * @property actions the `Action` values, such as `s3:GetObject`.
 * @property notActions the `NotAction` values.
 * @property resources the `Resource` values, ARNs of buckets and objects.
 * @property notResources the `NotResource` values.
 * @property conditions the `Condition` block: operator, then key, then the values.
 * @since 1.0.0
 */
@Serializable
public class PolicyStatement(
    @SerialName("Effect")
    public val effect: PolicyEffect,
    @SerialName("Sid")
    public val sid: String? = null,
    @SerialName("Principal")
    public val principal: PolicyPrincipal? = null,
    @SerialName("NotPrincipal")
    public val notPrincipal: PolicyPrincipal? = null,
    @SerialName("Action")
    @Serializable(with = PolicyValuesSerializer::class)
    public val actions: List<String> = emptyList(),
    @SerialName("NotAction")
    @Serializable(with = PolicyValuesSerializer::class)
    public val notActions: List<String> = emptyList(),
    @SerialName("Resource")
    @Serializable(with = PolicyValuesSerializer::class)
    public val resources: List<String> = emptyList(),
    @SerialName("NotResource")
    @Serializable(with = PolicyValuesSerializer::class)
    public val notResources: List<String> = emptyList(),
    @SerialName("Condition")
    public val conditions: Map<
        String,
        Map<
            String,
            @Serializable(with = PolicyValuesSerializer::class)
            List<String>,
            >,
        > =
        emptyMap(),
) {
    private val identity: List<Any?>
        get() = listOf(effect, sid, principal, notPrincipal, actions, notActions, resources, notResources, conditions)

    override fun equals(other: Any?): Boolean = other is PolicyStatement && other.identity == identity

    override fun hashCode(): Int = identity.hashCode()

    override fun toString(): String = Descriptions.describe(
        name = "PolicyStatement",
        parts = listOf(
            "effect" to effect,
            "sid" to sid,
            "principal" to principal,
            "notPrincipal" to notPrincipal,
            "actions" to actions,
            "notActions" to notActions,
            "resources" to resources,
            "notResources" to notResources,
            "conditions" to conditions,
        ),
    )
}

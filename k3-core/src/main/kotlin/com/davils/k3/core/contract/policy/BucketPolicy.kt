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

@file:OptIn(ExperimentalSerializationApi::class)

package com.davils.k3.core.contract.policy

import com.davils.k3.core.contract.internal.Descriptions
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * The policy of a bucket, a JSON document of the IAM policy language.
 *
 * @property statements the `Statement` list.
 * @property id the `Id`, or `null` if absent.
 * @property version the `Version` of the policy language, [VERSION] unless a stored policy says otherwise.
 * @since 1.0.0
 */
@Serializable
public class BucketPolicy(
    @SerialName("Statement")
    public val statements: List<PolicyStatement>,
    @SerialName("Id")
    public val id: String? = null,
    @SerialName("Version")
    @EncodeDefault
    public val version: String = VERSION,
) {
    private val identity: List<Any?> get() = listOf(statements, id, version)

    override fun equals(other: Any?): Boolean = other is BucketPolicy && other.identity == identity

    override fun hashCode(): Int = identity.hashCode()

    override fun toString(): String = Descriptions.describe(
        name = "BucketPolicy",
        parts = listOf("statements" to statements, "id" to id, "version" to version),
    )

    /**
     * The version of the policy language.
     *
     * @since 1.0.0
     */
    public companion object {
        /**
         * The current version of the policy language, `2012-10-17`.
         *
         * @since 1.0.0
         */
        public const val VERSION: String = "2012-10-17"
    }
}

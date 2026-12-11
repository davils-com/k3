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

package com.davils.k3.core.contract.access

import com.davils.k3.core.contract.internal.Descriptions
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * The `PublicAccessBlockConfiguration` element of S3 for the access control of a bucket or object.
 *
 * @property arePublicAclsBlocked the `BlockPublicAcls` element, or `null` if absent.
 * @property arePublicAclsIgnored the `IgnorePublicAcls` element, or `null` if absent.
 * @property isPublicPolicyBlocked the `BlockPublicPolicy` element, or `null` if absent.
 * @property arePublicBucketsRestricted the `RestrictPublicBuckets` element, or `null` if absent.
 * @since 1.0.0
 */
@Serializable
@SerialName("PublicAccessBlockConfiguration")
public class PublicAccessBlock(
    @SerialName("BlockPublicAcls")
    public val arePublicAclsBlocked: Boolean? = null,
    @SerialName("IgnorePublicAcls")
    public val arePublicAclsIgnored: Boolean? = null,
    @SerialName("BlockPublicPolicy")
    public val isPublicPolicyBlocked: Boolean? = null,
    @SerialName("RestrictPublicBuckets")
    public val arePublicBucketsRestricted: Boolean? = null,
) {
    private val identity: List<Any?>
        get() = listOf(
            arePublicAclsBlocked,
            arePublicAclsIgnored,
            isPublicPolicyBlocked,
            arePublicBucketsRestricted,
        )

    override fun equals(other: Any?): Boolean = other is PublicAccessBlock && other.identity == identity

    override fun hashCode(): Int = identity.hashCode()

    override fun toString(): String = Descriptions.describe(
        name = "PublicAccessBlock",
        parts = listOf(
            "arePublicAclsBlocked" to arePublicAclsBlocked,
            "arePublicAclsIgnored" to arePublicAclsIgnored,
            "isPublicPolicyBlocked" to isPublicPolicyBlocked,
            "arePublicBucketsRestricted" to arePublicBucketsRestricted,
        ),
    )
}

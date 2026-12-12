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

package com.davils.k3.client.settings

import com.davils.k3.client.internal.settings.BucketSetting
import com.davils.k3.client.internal.settings.PolicyDocument
import com.davils.k3.client.internal.settings.SettingFactory
import com.davils.k3.core.contract.access.AccessControlPolicy
import com.davils.k3.core.contract.access.OwnershipControls
import com.davils.k3.core.contract.access.PolicyStatus
import com.davils.k3.core.contract.access.PublicAccessBlock
import com.davils.k3.core.contract.policy.BucketPolicy

/**
 * Who may reach a bucket: its policy, whether it is public, the block of public access, the ownership of its objects
 * and its access control list.
 *
 * @since 1.0.0
 */
public class AccessSettings internal constructor(factory: SettingFactory) {
    /**
     * The bucket policy, a JSON document.
     *
     * @since 1.0.0
     */
    public val policy: RemovableSetting<BucketPolicy> = BucketSetting(
        factory.resourceOf(resource = "policy", name = "Policy"),
        PolicyDocument,
    )

    /**
     * Whether the policy makes the bucket public.
     *
     * @since 1.0.0
     */
    public val policyStatus: ReadableSetting<PolicyStatus> =
        factory.setting(resource = "policyStatus", name = "PolicyStatus", serializer = PolicyStatus.serializer())

    /**
     * The block of public access.
     *
     * @since 1.0.0
     */
    public val publicAccessBlock: RemovableSetting<PublicAccessBlock> =
        factory.setting(
            resource = "publicAccessBlock",
            name = "PublicAccessBlock",
            serializer = PublicAccessBlock.serializer(),
        )

    /**
     * Who owns the objects written to the bucket.
     *
     * @since 1.0.0
     */
    public val ownershipControls: RemovableSetting<OwnershipControls> =
        factory.setting(
            resource = "ownershipControls",
            name = "OwnershipControls",
            serializer = OwnershipControls.serializer(),
        )

    /**
     * The access control list of the bucket.
     *
     * @since 1.0.0
     */
    public val acl: Setting<AccessControlPolicy> = factory.setting(
        resource = "acl",
        name = "Acl",
        serializer = AccessControlPolicy.serializer(),
    )

    override fun toString(): String = "AccessSettings"
}

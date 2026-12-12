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

package com.davils.k3.client.objects

import com.davils.k3.client.internal.Descriptions
import com.davils.k3.core.encryption.Encryption
import com.davils.k3.core.model.BucketName
import com.davils.k3.core.model.ObjectKey
import com.davils.k3.core.model.VersionId

/**
 * The object a copy reads.
 *
 * @property bucket the bucket.
 * @property key the key.
 * @property versionId the version, or `null` for the current one.
 * @property conditions the preconditions on the source.
 * @property customerKey the key the source was encrypted with by the customer, or `null`.
 * @since 1.0.0
 */
public class CopySource(
    public val bucket: BucketName,
    public val key: ObjectKey,
    public val versionId: VersionId? = null,
    public val conditions: Conditions = Conditions.None,
    public val customerKey: Encryption.CustomerKey? = null,
) {
    private val identity: List<Any?> get() = listOf(bucket, key, versionId, conditions, customerKey)

    override fun equals(other: Any?): Boolean = other is CopySource && other.identity == identity

    override fun hashCode(): Int = identity.hashCode()

    override fun toString(): String = Descriptions.describe(
        "CopySource",
        "bucket" to bucket.value,
        "versionId" to versionId?.value,
    )
}

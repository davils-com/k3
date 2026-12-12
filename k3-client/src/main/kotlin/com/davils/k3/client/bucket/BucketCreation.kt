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

package com.davils.k3.client.bucket

import com.davils.k3.client.internal.Descriptions
import com.davils.k3.core.model.ObjectOwnership
import com.davils.k3.core.model.Region

/**
 * How a bucket is created.
 *
 * @property region the region of the bucket, or `null` for the region of the client.
 * @property isObjectLockEnabled whether object lock is enabled, which also enables versioning and cannot be undone.
 * @property ownership the object ownership, or `null` for the default of S3.
 * @since 1.0.0
 */
public class BucketCreation(
    public val region: Region? = null,
    public val isObjectLockEnabled: Boolean = false,
    public val ownership: ObjectOwnership? = null,
) {
    private val identity: List<Any?> get() = listOf(region, isObjectLockEnabled, ownership)

    override fun equals(other: Any?): Boolean = other is BucketCreation && other.identity == identity

    override fun hashCode(): Int = identity.hashCode()

    override fun toString(): String = Descriptions.describe(
        "BucketCreation",
        "region" to region?.value,
        "isObjectLockEnabled" to isObjectLockEnabled,
        "ownership" to ownership?.value,
    )
}

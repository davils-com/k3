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

import com.davils.k3.client.internal.engine.SubResource
import com.davils.k3.client.internal.execution.Executor
import com.davils.k3.core.contract.access.AccessControlPolicy
import com.davils.k3.core.failure.Failure
import com.davils.k3.core.model.BucketName
import com.davils.k3.core.model.ObjectKey
import com.davils.k3.core.model.VersionId
import com.davils.kore.core.outcome.Outcome

/**
 * The access control lists of the objects of one bucket. Buckets that enforce the ownership of the bucket owner,
 * the default of AWS since 2023, refuse every list but the default.
 *
 * Every function is safe to call from several coroutines at once.
 *
 * @property bucket the bucket.
 * @since 1.0.0
 */
public class ObjectAccess internal constructor(public val bucket: BucketName, executor: Executor) {
    private val acl = SubResource(bucket = bucket, executor = executor, resource = "acl", name = "Acl")

    /**
     * Reads the access control policy of the object [key].
     *
     * @param key the key.
     * @param versionId the version, or `null` for the current one.
     * @return the policy, or the failure.
     * @since 1.0.0
     */
    public suspend fun policy(key: ObjectKey, versionId: VersionId? = null): Outcome<AccessControlPolicy, Failure> =
        acl.read(key, versionId, AccessControlPolicy.serializer())

    /**
     * Replaces the access control list of the object [key] with [access].
     *
     * @param key the key.
     * @param access a canned list or a whole policy.
     * @param versionId the version, or `null` for the current one.
     * @return nothing, or the failure.
     * @since 1.0.0
     */
    public suspend fun grant(key: ObjectKey, access: Access, versionId: VersionId? = null): Outcome<Unit, Failure> =
        when (access) {
            is Access.Canned -> acl.put(key, versionId, mapOf(CANNED to access.acl.value))
            is Access.Policy -> acl.write(key, versionId, AccessControlPolicy.serializer() to access.policy)
        }

    override fun toString(): String = "ObjectAccess(${bucket.value})"

    private companion object {
        private const val CANNED: String = "x-amz-acl"
    }
}

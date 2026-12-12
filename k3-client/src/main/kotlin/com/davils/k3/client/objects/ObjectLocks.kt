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

import com.davils.k3.client.internal.engine.Headers
import com.davils.k3.client.internal.engine.SubResource
import com.davils.k3.client.internal.execution.Executor
import com.davils.k3.core.contract.lock.LegalHold
import com.davils.k3.core.contract.lock.ObjectRetention
import com.davils.k3.core.failure.Failure
import com.davils.k3.core.model.BucketName
import com.davils.k3.core.model.LegalHoldStatus
import com.davils.k3.core.model.ObjectKey
import com.davils.k3.core.model.VersionId
import com.davils.kore.core.outcome.Outcome
import com.davils.kore.core.outcome.map

/**
 * The retention and legal holds of the objects of one bucket with S3 Object Lock. Every call is idempotent.
 *
 * Every function is safe to call from several coroutines at once.
 *
 * @property bucket the bucket.
 * @since 1.0.0
 */
public class ObjectLocks internal constructor(public val bucket: BucketName, executor: Executor) {
    private val retentions = SubResource(
        bucket = bucket,
        executor = executor,
        resource = "retention",
        name = "Retention",
    )

    private val holds = SubResource(bucket = bucket, executor = executor, resource = "legal-hold", name = "LegalHold")

    /**
     * Reads the retention of the object [key].
     *
     * @param key the key.
     * @param versionId the version, or `null` for the current one.
     * @return the retention, or the failure.
     * @since 1.0.0
     */
    public suspend fun retention(key: ObjectKey, versionId: VersionId? = null): Outcome<ObjectRetention, Failure> =
        retentions.read(key, versionId, ObjectRetention.serializer())

    /**
     * Sets the retention of the object [key]. Shortening a retention in governance mode needs
     * [isGovernanceBypassed] and the permission to bypass it; compliance mode can never be shortened.
     *
     * @param key the key.
     * @param retention the retention.
     * @param versionId the version, or `null` for the current one.
     * @param isGovernanceBypassed whether a governance retention may be shortened or removed.
     * @return nothing, or the failure.
     * @since 1.0.0
     */
    public suspend fun retain(
        key: ObjectKey,
        retention: ObjectRetention,
        versionId: VersionId? = null,
        isGovernanceBypassed: Boolean = false,
    ): Outcome<Unit, Failure> = retentions.write(
        key = key,
        versionId = versionId,
        document = ObjectRetention.serializer() to retention,
        headers = Headers.optional(BYPASS to TRUE.takeIf { isGovernanceBypassed }),
    )

    /**
     * Reads whether a legal hold protects the object [key].
     *
     * @param key the key.
     * @param versionId the version, or `null` for the current one.
     * @return the status, or the failure.
     * @since 1.0.0
     */
    public suspend fun legalHold(key: ObjectKey, versionId: VersionId? = null): Outcome<LegalHoldStatus, Failure> =
        holds.read(key, versionId, LegalHold.serializer()).map { hold -> hold.status }

    /**
     * Places or lifts the legal hold of the object [key].
     *
     * @param key the key.
     * @param status the status.
     * @param versionId the version, or `null` for the current one.
     * @return nothing, or the failure.
     * @since 1.0.0
     */
    public suspend fun hold(
        key: ObjectKey,
        status: LegalHoldStatus,
        versionId: VersionId? = null,
    ): Outcome<Unit, Failure> = holds.write(key, versionId, LegalHold.serializer() to LegalHold(status))

    override fun toString(): String = "ObjectLocks(${bucket.value})"

    private companion object {
        private const val BYPASS: String = "x-amz-bypass-governance-retention"
        private const val TRUE: String = "true"
    }
}

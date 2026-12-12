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
import com.davils.k3.core.contract.common.Tag
import com.davils.k3.core.contract.tagging.Tagging
import com.davils.k3.core.failure.Failure
import com.davils.k3.core.model.BucketName
import com.davils.k3.core.model.ObjectKey
import com.davils.k3.core.model.VersionId
import com.davils.kore.core.outcome.Outcome
import com.davils.kore.core.outcome.map

/**
 * The tags of the objects of one bucket. Every call is idempotent and retried as the resilience of the client allows.
 *
 * Every function is safe to call from several coroutines at once.
 *
 * @property bucket the bucket.
 * @since 1.0.0
 */
public class ObjectTagging internal constructor(public val bucket: BucketName, executor: Executor) {
    private val tagging = SubResource(bucket = bucket, executor = executor, resource = "tagging", name = "Tagging")

    /**
     * Reads the tags of the object [key].
     *
     * @param key the key.
     * @param versionId the version, or `null` for the current one.
     * @return the tags, or the failure.
     * @since 1.0.0
     */
    public suspend fun tags(key: ObjectKey, versionId: VersionId? = null): Outcome<List<Tag>, Failure> =
        tagging.read(key, versionId, Tagging.serializer()).map { document -> document.tagSet }

    /**
     * Replaces the tags of the object [key] with [tags]; S3 allows at most 10.
     *
     * @param key the key.
     * @param tags the tags.
     * @param versionId the version, or `null` for the current one.
     * @return nothing, or the failure.
     * @since 1.0.0
     */
    public suspend fun tag(key: ObjectKey, tags: List<Tag>, versionId: VersionId? = null): Outcome<Unit, Failure> =
        tagging.write(key, versionId, Tagging.serializer() to Tagging(tags))

    /**
     * Removes every tag of the object [key].
     *
     * @param key the key.
     * @param versionId the version, or `null` for the current one.
     * @return nothing, or the failure.
     * @since 1.0.0
     */
    public suspend fun untag(key: ObjectKey, versionId: VersionId? = null): Outcome<Unit, Failure> =
        tagging.delete(key, versionId)

    override fun toString(): String = "ObjectTagging(${bucket.value})"
}

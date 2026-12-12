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

import com.davils.k3.client.internal.execution.Executor
import com.davils.k3.client.internal.settings.SettingFactory
import com.davils.k3.core.contract.tagging.Tagging
import com.davils.k3.core.model.BucketName

/**
 * The settings of one bucket, grouped by what they decide.
 *
 * Every function is safe to call from several coroutines at once.
 *
 * @property bucket the bucket.
 * @since 1.0.0
 */
public class BucketSettings internal constructor(public val bucket: BucketName, executor: Executor) {
    private val factory = SettingFactory(bucket, executor)

    /**
     * How the bucket keeps its objects.
     *
     * @since 1.0.0
     */
    public val storage: StorageSettings = StorageSettings(factory)

    /**
     * Who may reach the bucket.
     *
     * @since 1.0.0
     */
    public val access: AccessSettings = AccessSettings(factory)

    /**
     * How the bucket serves its objects.
     *
     * @since 1.0.0
     */
    public val delivery: DeliverySettings = DeliverySettings(factory)

    /**
     * What the bucket reports.
     *
     * @since 1.0.0
     */
    public val insights: InsightSettings = InsightSettings(factory)

    /**
     * The tags of the bucket.
     *
     * @since 1.0.0
     */
    public val tagging: RemovableSetting<Tagging> = factory.setting(
        resource = "tagging",
        name = "Tagging",
        serializer = Tagging.serializer(),
    )

    override fun toString(): String = "BucketSettings(${bucket.value})"
}

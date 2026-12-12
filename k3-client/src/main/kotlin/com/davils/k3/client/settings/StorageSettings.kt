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

import com.davils.k3.client.internal.settings.CatalogListing
import com.davils.k3.client.internal.settings.SettingFactory
import com.davils.k3.client.internal.settings.VersioningBucketSetting
import com.davils.k3.core.contract.encryption.EncryptionConfiguration
import com.davils.k3.core.contract.lifecycle.LifecycleConfiguration
import com.davils.k3.core.contract.lock.ObjectLockConfiguration
import com.davils.k3.core.contract.replication.ReplicationConfiguration
import com.davils.k3.core.contract.tiering.TieringConfiguration
import com.davils.k3.core.contract.tiering.TieringListing
import com.davils.k3.core.contract.versioning.VersioningConfiguration

/**
 * How a bucket keeps its objects: versioning, lifecycle, Object Lock, replication, default encryption and
 * Intelligent-Tiering.
 *
 * @since 1.0.0
 */
public class StorageSettings internal constructor(factory: SettingFactory) {
    /**
     * The versioning.
     *
     * @since 1.0.0
     */
    public val versioning: VersioningSetting =
        VersioningBucketSetting(
            factory.setting(
                resource = "versioning",
                name = "Versioning",
                serializer = VersioningConfiguration.serializer(),
            ),
        )

    /**
     * The lifecycle rules.
     *
     * @since 1.0.0
     */
    public val lifecycle: RemovableSetting<LifecycleConfiguration> =
        factory.setting(resource = "lifecycle", name = "Lifecycle", serializer = LifecycleConfiguration.serializer())

    /**
     * The configuration of Object Lock.
     *
     * @since 1.0.0
     */
    public val objectLock: Setting<ObjectLockConfiguration> =
        factory.setting(
            resource = "object-lock",
            name = "ObjectLockConfiguration",
            serializer = ObjectLockConfiguration.serializer(),
        )

    /**
     * The replication rules.
     *
     * @since 1.0.0
     */
    public val replication: RemovableSetting<ReplicationConfiguration> =
        factory.setting(
            resource = "replication",
            name = "Replication",
            serializer = ReplicationConfiguration.serializer(),
        )

    /**
     * The default encryption.
     *
     * @since 1.0.0
     */
    public val encryption: RemovableSetting<EncryptionConfiguration> =
        factory.setting(resource = "encryption", name = "Encryption", serializer = EncryptionConfiguration.serializer())

    /**
     * The configurations of S3 Intelligent-Tiering.
     *
     * @since 1.0.0
     */
    public val intelligentTiering: SettingCatalog<TieringConfiguration> = factory.catalog(
        resource = "intelligent-tiering",
        name = "IntelligentTieringConfiguration",
        listing = CatalogListing(
            item = TieringConfiguration.serializer(),
            page = TieringListing.serializer(),
            items = { page -> page.configurations },
            next = { page -> page.nextContinuationToken },
        ),
    )

    override fun toString(): String = "StorageSettings"
}

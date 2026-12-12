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
import com.davils.k3.client.internal.settings.MetadataTableBucketSetting
import com.davils.k3.client.internal.settings.SettingFactory
import com.davils.k3.core.contract.analytics.AnalyticsConfiguration
import com.davils.k3.core.contract.analytics.AnalyticsListing
import com.davils.k3.core.contract.inventory.InventoryConfiguration
import com.davils.k3.core.contract.inventory.InventoryListing
import com.davils.k3.core.contract.logging.LoggingStatus
import com.davils.k3.core.contract.metrics.MetricsConfiguration
import com.davils.k3.core.contract.metrics.MetricsListing
import com.davils.k3.core.contract.notification.NotificationConfiguration

/**
 * What a bucket reports: server access logs, event notifications, analytics, inventories, metrics and its S3
 * Metadata table.
 *
 * @since 1.0.0
 */
public class InsightSettings internal constructor(factory: SettingFactory) {
    /**
     * The server access logs.
     *
     * @since 1.0.0
     */
    public val logging: Setting<LoggingStatus> = factory.setting(
        resource = "logging",
        name = "Logging",
        serializer = LoggingStatus.serializer(),
    )

    /**
     * The event notifications.
     *
     * @since 1.0.0
     */
    public val notification: Setting<NotificationConfiguration> =
        factory.setting(
            resource = "notification",
            name = "NotificationConfiguration",
            serializer = NotificationConfiguration.serializer(),
        )

    /**
     * The configurations of storage class analysis.
     *
     * @since 1.0.0
     */
    public val analytics: SettingCatalog<AnalyticsConfiguration> = factory.catalog(
        resource = "analytics",
        name = "AnalyticsConfiguration",
        listing = CatalogListing(
            item = AnalyticsConfiguration.serializer(),
            page = AnalyticsListing.serializer(),
            items = { page -> page.configurations },
            next = { page -> page.nextContinuationToken },
        ),
    )

    /**
     * The configurations of S3 Inventory.
     *
     * @since 1.0.0
     */
    public val inventory: SettingCatalog<InventoryConfiguration> = factory.catalog(
        resource = "inventory",
        name = "InventoryConfiguration",
        listing = CatalogListing(
            item = InventoryConfiguration.serializer(),
            page = InventoryListing.serializer(),
            items = { page -> page.configurations },
            next = { page -> page.nextContinuationToken },
        ),
    )

    /**
     * The configurations of request metrics.
     *
     * @since 1.0.0
     */
    public val metrics: SettingCatalog<MetricsConfiguration> = factory.catalog(
        resource = "metrics",
        name = "MetricsConfiguration",
        listing = CatalogListing(
            item = MetricsConfiguration.serializer(),
            page = MetricsListing.serializer(),
            items = { page -> page.configurations },
            next = { page -> page.nextContinuationToken },
        ),
    )

    /**
     * The S3 Metadata table.
     *
     * @since 1.0.0
     */
    public val metadataTable: MetadataTableSetting =
        MetadataTableBucketSetting(factory.resourceOf(resource = "metadataTable", name = "MetadataTableConfiguration"))

    override fun toString(): String = "InsightSettings"
}

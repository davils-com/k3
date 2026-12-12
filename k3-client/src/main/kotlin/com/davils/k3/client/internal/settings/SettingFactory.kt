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

package com.davils.k3.client.internal.settings

import com.davils.k3.client.internal.execution.Executor
import com.davils.k3.core.model.BucketName
import kotlinx.serialization.KSerializer

internal class SettingFactory(private val bucket: BucketName, private val executor: Executor) {
    fun <T> setting(resource: String, name: String, serializer: KSerializer<T>): BucketSetting<T> =
        BucketSetting(resourceOf(resource, name), XmlDocument(serializer))

    fun <T, L> catalog(resource: String, name: String, listing: CatalogListing<T, L>): BucketCatalog<T, L> =
        BucketCatalog(resourceOf(resource, name), XmlDocument(listing.item), listing)

    fun resourceOf(resource: String, name: String): SettingResource =
        SettingResource(bucket = bucket, executor = executor, resource = resource, name = name)
}

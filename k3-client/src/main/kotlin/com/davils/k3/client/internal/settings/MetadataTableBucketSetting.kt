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

import com.davils.k3.auth.request.Method
import com.davils.k3.client.settings.MetadataTableSetting
import com.davils.k3.core.contract.metadata.MetadataTable
import com.davils.k3.core.contract.metadata.MetadataTableConfiguration
import com.davils.k3.core.failure.Failure
import com.davils.kore.core.outcome.Outcome

internal class MetadataTableBucketSetting(private val resource: SettingResource) : MetadataTableSetting {
    private val table = XmlDocument(MetadataTable.serializer())

    private val configurations = XmlDocument(MetadataTableConfiguration.serializer())

    override suspend fun get(): Outcome<MetadataTable, Failure> =
        resource.read(resource.request("Get", Method.Get), table)

    override suspend fun create(configuration: MetadataTableConfiguration): Outcome<Unit, Failure> =
        resource.write(resource.request("Create", Method.Post), configurations, configuration)

    override suspend fun delete(): Outcome<Unit, Failure> = resource.remove(resource.request("Delete", Method.Delete))

    override fun toString(): String = "MetadataTableBucketSetting($resource)"
}

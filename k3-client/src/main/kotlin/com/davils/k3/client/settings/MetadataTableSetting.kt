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

import com.davils.k3.core.contract.metadata.MetadataTable
import com.davils.k3.core.contract.metadata.MetadataTableConfiguration
import com.davils.k3.core.failure.Failure
import com.davils.kore.core.outcome.Outcome

/**
 * The S3 Metadata table of a bucket, kept in an S3 table bucket.
 *
 * @since 1.0.0
 */
public interface MetadataTableSetting : ReadableSetting<MetadataTable> {
    /**
     * Creates the metadata table. It is retried only when it provably never reached S3.
     *
     * @param configuration where the table lives.
     * @return nothing, or the failure.
     * @since 1.0.0
     */
    public suspend fun create(configuration: MetadataTableConfiguration): Outcome<Unit, Failure>

    /**
     * Removes the configuration of the metadata table; the table itself stays.
     *
     * @return nothing, or the failure.
     * @since 1.0.0
     */
    public suspend fun delete(): Outcome<Unit, Failure>
}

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

package com.davils.k3.core.contract.fixture

import com.davils.k3.core.contract.bucket.BucketSummary
import com.davils.k3.core.contract.bucket.DirectoryBucketListing
import com.davils.k3.core.contract.metadata.MetadataTable
import com.davils.k3.core.contract.metadata.MetadataTableConfiguration
import com.davils.k3.core.contract.metadata.MetadataTableDestination
import com.davils.k3.core.contract.metadata.MetadataTableError
import com.davils.k3.core.contract.metadata.TablesDestination
import com.davils.k3.core.contract.metadata.TablesDestinationResult
import com.davils.k3.core.contract.select.SelectProgress
import com.davils.k3.core.contract.select.SelectStats
import com.davils.k3.core.model.BucketName
import com.davils.k3.core.model.MetadataTableStatus
import kotlin.time.Instant

private const val NAME: String = "value"
private const val BYTES: Long = 42

private val destination = TablesDestinationResult(
    tableBucketArn = NAME,
    tableName = NAME,
    tableArn = NAME,
    tableNamespace = NAME,
)

private val table = MetadataTable(
    configuration = MetadataTableDestination(destination),
    status = MetadataTableStatus.Failed,
)

private val summary = BucketSummary(
    name = BucketName.parse("bucket--usw2-az1--x-s3"),
    creationDate = Instant.parse("2026-11-13T10:15:30Z"),
    bucketRegion = "us-west-2",
)

internal val moreContractSamples: List<ContractSample<*>> = listOf(
    ContractSample(
        serializer = TablesDestination.serializer(),
        full = TablesDestination(NAME, NAME),
        minimal = TablesDestination(NAME, NAME),
        hasRequired = true,
    ),
    ContractSample(
        serializer = TablesDestinationResult.serializer(),
        full = destination,
        minimal = destination,
        hasRequired = true,
    ),
    ContractSample(
        serializer = MetadataTableDestination.serializer(),
        full = MetadataTableDestination(destination),
        minimal = MetadataTableDestination(destination),
        hasRequired = true,
    ),
    ContractSample(
        serializer = MetadataTableConfiguration.serializer(),
        full = MetadataTableConfiguration(TablesDestination(NAME, NAME)),
        minimal = MetadataTableConfiguration(TablesDestination(NAME, NAME)),
        hasRequired = true,
    ),
    ContractSample(
        serializer = MetadataTable.serializer(),
        full = MetadataTable(
            configuration = table.configuration,
            status = table.status,
            error = MetadataTableError(errorCode = NAME, errorMessage = NAME),
        ),
        minimal = table,
        hasRequired = true,
    ),
    ContractSample(
        serializer = MetadataTableError.serializer(),
        full = MetadataTableError(errorCode = NAME, errorMessage = NAME),
        minimal = MetadataTableError(),
        hasRequired = false,
    ),
    ContractSample(
        serializer = DirectoryBucketListing.serializer(),
        full = DirectoryBucketListing(buckets = listOf(summary), continuationToken = NAME),
        minimal = DirectoryBucketListing(),
        hasRequired = false,
    ),
    ContractSample(
        serializer = SelectStats.serializer(),
        full = SelectStats(bytesScanned = BYTES, bytesProcessed = BYTES, bytesReturned = BYTES),
        minimal = SelectStats(bytesScanned = 0, bytesProcessed = 0, bytesReturned = 0),
        hasRequired = true,
    ),
    ContractSample(
        serializer = SelectProgress.serializer(),
        full = SelectProgress(bytesScanned = BYTES, bytesProcessed = BYTES, bytesReturned = BYTES),
        minimal = SelectProgress(bytesScanned = 0, bytesProcessed = 0, bytesReturned = 0),
        hasRequired = true,
    ),
)

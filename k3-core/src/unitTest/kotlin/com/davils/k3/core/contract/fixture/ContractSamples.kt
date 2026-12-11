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

import com.davils.k3.core.contract.accelerate.AccelerateConfiguration
import com.davils.k3.core.contract.access.AccessControlPolicy
import com.davils.k3.core.contract.access.OwnershipControls
import com.davils.k3.core.contract.access.OwnershipRule
import com.davils.k3.core.contract.access.PolicyStatus
import com.davils.k3.core.contract.access.PublicAccessBlock
import com.davils.k3.core.contract.analytics.AnalyticsBucketDestination
import com.davils.k3.core.contract.analytics.AnalyticsConfiguration
import com.davils.k3.core.contract.analytics.AnalyticsDestination
import com.davils.k3.core.contract.analytics.AnalyticsExport
import com.davils.k3.core.contract.analytics.AnalyticsListing
import com.davils.k3.core.contract.analytics.StorageClassAnalysis
import com.davils.k3.core.contract.attributes.ObjectAttributes
import com.davils.k3.core.contract.attributes.ObjectPart
import com.davils.k3.core.contract.attributes.ObjectParts
import com.davils.k3.core.contract.bucket.BucketInfo
import com.davils.k3.core.contract.bucket.BucketListing
import com.davils.k3.core.contract.bucket.BucketLocationInfo
import com.davils.k3.core.contract.bucket.BucketSummary
import com.davils.k3.core.contract.bucket.CreateBucketConfiguration
import com.davils.k3.core.contract.bucket.LocationConstraint
import com.davils.k3.core.contract.common.ChecksumValues
import com.davils.k3.core.contract.common.Grant
import com.davils.k3.core.contract.common.Grantee
import com.davils.k3.core.contract.common.Initiator
import com.davils.k3.core.contract.common.Owner
import com.davils.k3.core.contract.common.RuleFilter
import com.davils.k3.core.contract.common.RuleFilterAnd
import com.davils.k3.core.contract.common.Status
import com.davils.k3.core.contract.common.Tag
import com.davils.k3.core.contract.cors.CorsConfiguration
import com.davils.k3.core.contract.cors.CorsRule
import com.davils.k3.core.contract.delete.DeleteErrorEntry
import com.davils.k3.core.contract.delete.DeleteRequest
import com.davils.k3.core.contract.delete.DeleteResult
import com.davils.k3.core.contract.delete.DeletedEntry
import com.davils.k3.core.contract.delete.ObjectIdentifier
import com.davils.k3.core.contract.encryption.EncryptionConfiguration
import com.davils.k3.core.contract.encryption.EncryptionDefault
import com.davils.k3.core.contract.encryption.EncryptionRule
import com.davils.k3.core.contract.error.ErrorBody
import com.davils.k3.core.contract.inventory.InventoryBucketDestination
import com.davils.k3.core.contract.inventory.InventoryConfiguration
import com.davils.k3.core.contract.inventory.InventoryDestination
import com.davils.k3.core.contract.inventory.InventoryFilter
import com.davils.k3.core.contract.inventory.InventoryListing
import com.davils.k3.core.contract.inventory.InventorySchedule
import com.davils.k3.core.contract.lifecycle.AbortIncompleteMultipartUpload
import com.davils.k3.core.contract.lifecycle.Expiration
import com.davils.k3.core.contract.lifecycle.LifecycleConfiguration
import com.davils.k3.core.contract.lifecycle.LifecycleRule
import com.davils.k3.core.contract.lifecycle.NoncurrentVersionExpiration
import com.davils.k3.core.contract.lifecycle.NoncurrentVersionTransition
import com.davils.k3.core.contract.lifecycle.Transition
import com.davils.k3.core.contract.listing.CommonPrefix
import com.davils.k3.core.contract.listing.DeleteMarkerEntry
import com.davils.k3.core.contract.listing.ObjectListing
import com.davils.k3.core.contract.listing.ObjectSummary
import com.davils.k3.core.contract.listing.ObjectVersion
import com.davils.k3.core.contract.listing.RestoreStatus
import com.davils.k3.core.contract.listing.VersionListing
import com.davils.k3.core.contract.lock.DefaultRetention
import com.davils.k3.core.contract.lock.LegalHold
import com.davils.k3.core.contract.lock.ObjectLockConfiguration
import com.davils.k3.core.contract.lock.ObjectLockRule
import com.davils.k3.core.contract.lock.ObjectRetention
import com.davils.k3.core.contract.logging.LoggingEnabled
import com.davils.k3.core.contract.logging.LoggingStatus
import com.davils.k3.core.contract.metrics.MetricsConfiguration
import com.davils.k3.core.contract.metrics.MetricsListing
import com.davils.k3.core.contract.multipart.CompleteMultipartUpload
import com.davils.k3.core.contract.multipart.CompletedPart
import com.davils.k3.core.contract.multipart.CompletedUpload
import com.davils.k3.core.contract.multipart.CopiedObject
import com.davils.k3.core.contract.multipart.CopiedPart
import com.davils.k3.core.contract.multipart.InitiatedUpload
import com.davils.k3.core.contract.multipart.PartListing
import com.davils.k3.core.contract.multipart.PartSummary
import com.davils.k3.core.contract.multipart.UploadListing
import com.davils.k3.core.contract.multipart.UploadSummary
import com.davils.k3.core.contract.notification.EventBridgeConfiguration
import com.davils.k3.core.contract.notification.FilterRule
import com.davils.k3.core.contract.notification.KeyFilter
import com.davils.k3.core.contract.notification.LambdaConfiguration
import com.davils.k3.core.contract.notification.NotificationConfiguration
import com.davils.k3.core.contract.notification.NotificationFilter
import com.davils.k3.core.contract.notification.QueueConfiguration
import com.davils.k3.core.contract.notification.TopicConfiguration
import com.davils.k3.core.contract.payment.RequestPaymentConfiguration
import com.davils.k3.core.contract.replication.AccessControlTranslation
import com.davils.k3.core.contract.replication.ReplicaEncryption
import com.davils.k3.core.contract.replication.ReplicationConfiguration
import com.davils.k3.core.contract.replication.ReplicationDestination
import com.davils.k3.core.contract.replication.ReplicationMetrics
import com.davils.k3.core.contract.replication.ReplicationMinutes
import com.davils.k3.core.contract.replication.ReplicationRule
import com.davils.k3.core.contract.replication.ReplicationTime
import com.davils.k3.core.contract.replication.SourceSelectionCriteria
import com.davils.k3.core.contract.restore.GlacierJobParameters
import com.davils.k3.core.contract.restore.RestoreRequest
import com.davils.k3.core.contract.select.CsvInput
import com.davils.k3.core.contract.select.CsvOutput
import com.davils.k3.core.contract.select.InputSerialization
import com.davils.k3.core.contract.select.JsonInput
import com.davils.k3.core.contract.select.JsonOutput
import com.davils.k3.core.contract.select.OutputSerialization
import com.davils.k3.core.contract.select.ParquetInput
import com.davils.k3.core.contract.select.RequestProgress
import com.davils.k3.core.contract.select.ScanRange
import com.davils.k3.core.contract.select.SelectRequest
import com.davils.k3.core.contract.session.SessionCredentials
import com.davils.k3.core.contract.session.SessionResult
import com.davils.k3.core.contract.tagging.Tagging
import com.davils.k3.core.contract.tiering.Tiering
import com.davils.k3.core.contract.tiering.TieringConfiguration
import com.davils.k3.core.contract.tiering.TieringListing
import com.davils.k3.core.contract.versioning.VersioningConfiguration
import com.davils.k3.core.contract.website.IndexDocument
import com.davils.k3.core.contract.website.Redirect
import com.davils.k3.core.contract.website.RedirectAllRequestsTo
import com.davils.k3.core.contract.website.RoutingCondition
import com.davils.k3.core.contract.website.RoutingRule
import com.davils.k3.core.contract.website.WebsiteConfiguration
import com.davils.k3.core.contract.website.WebsiteErrorDocument
import com.davils.k3.core.model.AccessTier
import com.davils.k3.core.model.BucketName
import com.davils.k3.core.model.ETag
import com.davils.k3.core.model.EncryptionAlgorithm
import com.davils.k3.core.model.Frequency
import com.davils.k3.core.model.InventoryFormat
import com.davils.k3.core.model.LegalHoldStatus
import com.davils.k3.core.model.NotificationEvent
import com.davils.k3.core.model.ObjectKey
import com.davils.k3.core.model.ObjectOwnership
import com.davils.k3.core.model.Payer
import com.davils.k3.core.model.Permission
import com.davils.k3.core.model.RetentionMode
import com.davils.k3.core.model.RetrievalTier
import com.davils.k3.core.model.RuleStatus
import com.davils.k3.core.model.StorageClass
import com.davils.k3.core.model.UploadId
import com.davils.k3.core.model.VersionId
import com.davils.k3.core.model.VersioningStatus
import kotlin.time.Instant

private const val TEXT: String = "text"
private const val NUMBER: Int = 7
private const val SIZE: Long = 1_048_576L
private val MOMENT: Instant = Instant.parse("2026-11-13T10:15:30Z")
private val BUCKET: BucketName = BucketName.parse("bucket")
private val KEY: ObjectKey = ObjectKey.parse("photos/a.jpg")

internal val contractSamples: List<ContractSample<*>> = listOf(
    ContractSample(
        serializer = AccelerateConfiguration.serializer(),
        full = AccelerateConfiguration(
            status = VersioningStatus.Enabled,
        ),
        minimal = AccelerateConfiguration(),
        hasRequired = false,
    ),
    ContractSample(
        serializer = AccessControlPolicy.serializer(),
        full = AccessControlPolicy(
            owner = Owner(
                id = TEXT,
                displayName = TEXT,
            ),
            grants = listOf(
                Grant(
                    grantee = Grantee.CanonicalUser(id = TEXT, displayName = TEXT),
                    permission = Permission.Read,
                ),
            ),
        ),
        minimal = AccessControlPolicy(),
        hasRequired = false,
    ),
    ContractSample(
        serializer = OwnershipControls.serializer(),
        full = OwnershipControls(
            rules = listOf(
                OwnershipRule(
                    objectOwnership = ObjectOwnership.BucketOwnerEnforced,
                ),
            ),
        ),
        minimal = OwnershipControls(),
        hasRequired = false,
    ),
    ContractSample(
        serializer = OwnershipRule.serializer(),
        full = OwnershipRule(
            objectOwnership = ObjectOwnership.BucketOwnerEnforced,
        ),
        minimal = OwnershipRule(
            objectOwnership = ObjectOwnership.BucketOwnerEnforced,
        ),
        hasRequired = true,
    ),
    ContractSample(
        serializer = PolicyStatus.serializer(),
        full = PolicyStatus(
            isPublic = true,
        ),
        minimal = PolicyStatus(
            isPublic = true,
        ),
        hasRequired = true,
    ),
    ContractSample(
        serializer = PublicAccessBlock.serializer(),
        full = PublicAccessBlock(
            arePublicAclsBlocked = true,
            arePublicAclsIgnored = true,
            isPublicPolicyBlocked = true,
            arePublicBucketsRestricted = true,
        ),
        minimal = PublicAccessBlock(),
        hasRequired = false,
    ),
    ContractSample(
        serializer = AnalyticsBucketDestination.serializer(),
        full = AnalyticsBucketDestination(
            format = TEXT,
            bucketAccountId = TEXT,
            bucket = TEXT,
            prefix = TEXT,
        ),
        minimal = AnalyticsBucketDestination(
            format = TEXT,
            bucket = TEXT,
        ),
        hasRequired = true,
    ),
    ContractSample(
        serializer = AnalyticsConfiguration.serializer(),
        full = AnalyticsConfiguration(
            id = TEXT,
            filter = RuleFilter(
                prefix = TEXT,
                tag = Tag(
                    key = TEXT,
                    value = TEXT,
                ),
                objectSizeGreaterThan = SIZE,
                objectSizeLessThan = SIZE,
                accessPointArn = TEXT,
                and = RuleFilterAnd(
                    prefix = TEXT,
                    tags = listOf(
                        Tag(
                            key = TEXT,
                            value = TEXT,
                        ),
                    ),
                    objectSizeGreaterThan = SIZE,
                    objectSizeLessThan = SIZE,
                    accessPointArn = TEXT,
                ),
            ),
            storageClassAnalysis = StorageClassAnalysis(
                dataExport = AnalyticsExport(
                    outputSchemaVersion = TEXT,
                    destination = AnalyticsDestination(
                        bucketDestination = AnalyticsBucketDestination(
                            format = TEXT,
                            bucketAccountId = TEXT,
                            bucket = TEXT,
                            prefix = TEXT,
                        ),
                    ),
                ),
            ),
        ),
        minimal = AnalyticsConfiguration(
            id = TEXT,
            storageClassAnalysis = StorageClassAnalysis(),
        ),
        hasRequired = true,
    ),
    ContractSample(
        serializer = AnalyticsDestination.serializer(),
        full = AnalyticsDestination(
            bucketDestination = AnalyticsBucketDestination(
                format = TEXT,
                bucketAccountId = TEXT,
                bucket = TEXT,
                prefix = TEXT,
            ),
        ),
        minimal = AnalyticsDestination(
            bucketDestination = AnalyticsBucketDestination(
                format = TEXT,
                bucket = TEXT,
            ),
        ),
        hasRequired = true,
    ),
    ContractSample(
        serializer = AnalyticsExport.serializer(),
        full = AnalyticsExport(
            outputSchemaVersion = TEXT,
            destination = AnalyticsDestination(
                bucketDestination = AnalyticsBucketDestination(
                    format = TEXT,
                    bucketAccountId = TEXT,
                    bucket = TEXT,
                    prefix = TEXT,
                ),
            ),
        ),
        minimal = AnalyticsExport(
            outputSchemaVersion = TEXT,
            destination = AnalyticsDestination(
                bucketDestination = AnalyticsBucketDestination(
                    format = TEXT,
                    bucket = TEXT,
                ),
            ),
        ),
        hasRequired = true,
    ),
    ContractSample(
        serializer = AnalyticsListing.serializer(),
        full = AnalyticsListing(
            configurations = listOf(
                AnalyticsConfiguration(
                    id = TEXT,
                    filter = RuleFilter(
                        prefix = TEXT,
                        tag = Tag(
                            key = TEXT,
                            value = TEXT,
                        ),
                        objectSizeGreaterThan = SIZE,
                        objectSizeLessThan = SIZE,
                        accessPointArn = TEXT,
                        and = RuleFilterAnd(
                            prefix = TEXT,
                            tags = listOf(
                                Tag(
                                    key = TEXT,
                                    value = TEXT,
                                ),
                            ),
                            objectSizeGreaterThan = SIZE,
                            objectSizeLessThan = SIZE,
                            accessPointArn = TEXT,
                        ),
                    ),
                    storageClassAnalysis = StorageClassAnalysis(
                        dataExport = AnalyticsExport(
                            outputSchemaVersion = TEXT,
                            destination = AnalyticsDestination(
                                bucketDestination = AnalyticsBucketDestination(
                                    format = TEXT,
                                    bucketAccountId = TEXT,
                                    bucket = TEXT,
                                    prefix = TEXT,
                                ),
                            ),
                        ),
                    ),
                ),
            ),
            isTruncated = true,
            continuationToken = TEXT,
            nextContinuationToken = TEXT,
        ),
        minimal = AnalyticsListing(),
        hasRequired = false,
    ),
    ContractSample(
        serializer = StorageClassAnalysis.serializer(),
        full = StorageClassAnalysis(
            dataExport = AnalyticsExport(
                outputSchemaVersion = TEXT,
                destination = AnalyticsDestination(
                    bucketDestination = AnalyticsBucketDestination(
                        format = TEXT,
                        bucketAccountId = TEXT,
                        bucket = TEXT,
                        prefix = TEXT,
                    ),
                ),
            ),
        ),
        minimal = StorageClassAnalysis(),
        hasRequired = false,
    ),
    ContractSample(
        serializer = ObjectAttributes.serializer(),
        full = ObjectAttributes(
            eTag = ETag.parse("e1"),
            checksum = ChecksumValues(
                checksumCrc32 = TEXT,
                checksumCrc32c = TEXT,
                checksumCrc64Nvme = TEXT,
                checksumSha1 = TEXT,
                checksumSha256 = TEXT,
                checksumType = TEXT,
            ),
            objectParts = ObjectParts(
                totalPartsCount = NUMBER,
                partNumberMarker = NUMBER,
                nextPartNumberMarker = NUMBER,
                maxParts = NUMBER,
                isTruncated = true,
                parts = listOf(
                    ObjectPart(
                        partNumber = NUMBER,
                        size = SIZE,
                        checksumCrc32 = TEXT,
                        checksumCrc32c = TEXT,
                        checksumCrc64Nvme = TEXT,
                        checksumSha1 = TEXT,
                        checksumSha256 = TEXT,
                    ),
                ),
            ),
            storageClass = StorageClass.Standard,
            objectSize = SIZE,
        ),
        minimal = ObjectAttributes(),
        hasRequired = false,
    ),
    ContractSample(
        serializer = ObjectPart.serializer(),
        full = ObjectPart(
            partNumber = NUMBER,
            size = SIZE,
            checksumCrc32 = TEXT,
            checksumCrc32c = TEXT,
            checksumCrc64Nvme = TEXT,
            checksumSha1 = TEXT,
            checksumSha256 = TEXT,
        ),
        minimal = ObjectPart(
            partNumber = NUMBER,
        ),
        hasRequired = true,
    ),
    ContractSample(
        serializer = ObjectParts.serializer(),
        full = ObjectParts(
            totalPartsCount = NUMBER,
            partNumberMarker = NUMBER,
            nextPartNumberMarker = NUMBER,
            maxParts = NUMBER,
            isTruncated = true,
            parts = listOf(
                ObjectPart(
                    partNumber = NUMBER,
                    size = SIZE,
                    checksumCrc32 = TEXT,
                    checksumCrc32c = TEXT,
                    checksumCrc64Nvme = TEXT,
                    checksumSha1 = TEXT,
                    checksumSha256 = TEXT,
                ),
            ),
        ),
        minimal = ObjectParts(),
        hasRequired = false,
    ),
    ContractSample(
        serializer = BucketInfo.serializer(),
        full = BucketInfo(
            dataRedundancy = TEXT,
            type = TEXT,
        ),
        minimal = BucketInfo(),
        hasRequired = false,
    ),
    ContractSample(
        serializer = BucketListing.serializer(),
        full = BucketListing(
            owner = Owner(
                id = TEXT,
                displayName = TEXT,
            ),
            buckets = listOf(
                BucketSummary(
                    name = BUCKET,
                    creationDate = MOMENT,
                    bucketRegion = TEXT,
                ),
            ),
            continuationToken = TEXT,
            prefix = TEXT,
        ),
        minimal = BucketListing(),
        hasRequired = false,
    ),
    ContractSample(
        serializer = BucketLocationInfo.serializer(),
        full = BucketLocationInfo(
            name = TEXT,
            type = TEXT,
        ),
        minimal = BucketLocationInfo(),
        hasRequired = false,
    ),
    ContractSample(
        serializer = BucketSummary.serializer(),
        full = BucketSummary(
            name = BUCKET,
            creationDate = MOMENT,
            bucketRegion = TEXT,
        ),
        minimal = BucketSummary(
            name = BUCKET,
            creationDate = MOMENT,
        ),
        hasRequired = true,
    ),
    ContractSample(
        serializer = CreateBucketConfiguration.serializer(),
        full = CreateBucketConfiguration(
            locationConstraint = TEXT,
            location = BucketLocationInfo(
                name = TEXT,
                type = TEXT,
            ),
            bucket = BucketInfo(
                dataRedundancy = TEXT,
                type = TEXT,
            ),
        ),
        minimal = CreateBucketConfiguration(),
        hasRequired = false,
    ),
    ContractSample(
        serializer = LocationConstraint.serializer(),
        full = LocationConstraint(
            value = TEXT,
        ),
        minimal = LocationConstraint(
            value = TEXT,
        ),
        hasRequired = false,
    ),
    ContractSample(
        serializer = ChecksumValues.serializer(),
        full = ChecksumValues(
            checksumCrc32 = TEXT,
            checksumCrc32c = TEXT,
            checksumCrc64Nvme = TEXT,
            checksumSha1 = TEXT,
            checksumSha256 = TEXT,
            checksumType = TEXT,
        ),
        minimal = ChecksumValues(),
        hasRequired = false,
    ),
    ContractSample(
        serializer = Grant.serializer(),
        full = Grant(
            grantee = Grantee.CanonicalUser(id = TEXT, displayName = TEXT),
            permission = Permission.Read,
        ),
        minimal = Grant(),
        hasRequired = false,
    ),
    ContractSample(
        serializer = Initiator.serializer(),
        full = Initiator(
            id = TEXT,
            displayName = TEXT,
        ),
        minimal = Initiator(),
        hasRequired = false,
    ),
    ContractSample(
        serializer = Owner.serializer(),
        full = Owner(
            id = TEXT,
            displayName = TEXT,
        ),
        minimal = Owner(),
        hasRequired = false,
    ),
    ContractSample(
        serializer = RuleFilter.serializer(),
        full = RuleFilter(
            prefix = TEXT,
            tag = Tag(
                key = TEXT,
                value = TEXT,
            ),
            objectSizeGreaterThan = SIZE,
            objectSizeLessThan = SIZE,
            accessPointArn = TEXT,
            and = RuleFilterAnd(
                prefix = TEXT,
                tags = listOf(
                    Tag(
                        key = TEXT,
                        value = TEXT,
                    ),
                ),
                objectSizeGreaterThan = SIZE,
                objectSizeLessThan = SIZE,
                accessPointArn = TEXT,
            ),
        ),
        minimal = RuleFilter(),
        hasRequired = false,
    ),
    ContractSample(
        serializer = RuleFilterAnd.serializer(),
        full = RuleFilterAnd(
            prefix = TEXT,
            tags = listOf(
                Tag(
                    key = TEXT,
                    value = TEXT,
                ),
            ),
            objectSizeGreaterThan = SIZE,
            objectSizeLessThan = SIZE,
            accessPointArn = TEXT,
        ),
        minimal = RuleFilterAnd(),
        hasRequired = false,
    ),
    ContractSample(
        serializer = Status.serializer(),
        full = Status(
            status = RuleStatus.Enabled,
        ),
        minimal = Status(
            status = RuleStatus.Enabled,
        ),
        hasRequired = true,
    ),
    ContractSample(
        serializer = Tag.serializer(),
        full = Tag(
            key = TEXT,
            value = TEXT,
        ),
        minimal = Tag(
            key = TEXT,
            value = TEXT,
        ),
        hasRequired = true,
    ),
    ContractSample(
        serializer = CorsConfiguration.serializer(),
        full = CorsConfiguration(
            rules = listOf(
                CorsRule(
                    id = TEXT,
                    allowedHeaders = listOf(TEXT),
                    allowedMethods = listOf(TEXT),
                    allowedOrigins = listOf(TEXT),
                    exposeHeaders = listOf(TEXT),
                    maxAgeSeconds = NUMBER,
                ),
            ),
        ),
        minimal = CorsConfiguration(),
        hasRequired = false,
    ),
    ContractSample(
        serializer = CorsRule.serializer(),
        full = CorsRule(
            id = TEXT,
            allowedHeaders = listOf(TEXT),
            allowedMethods = listOf(TEXT),
            allowedOrigins = listOf(TEXT),
            exposeHeaders = listOf(TEXT),
            maxAgeSeconds = NUMBER,
        ),
        minimal = CorsRule(),
        hasRequired = false,
    ),
    ContractSample(
        serializer = DeleteErrorEntry.serializer(),
        full = DeleteErrorEntry(
            key = KEY,
            versionId = VersionId.parse("v1"),
            code = TEXT,
            message = TEXT,
        ),
        minimal = DeleteErrorEntry(),
        hasRequired = false,
    ),
    ContractSample(
        serializer = DeleteRequest.serializer(),
        full = DeleteRequest(
            objects = listOf(
                ObjectIdentifier(
                    key = KEY,
                    versionId = VersionId.parse("v1"),
                    eTag = ETag.parse("e1"),
                    lastModifiedTime = MOMENT,
                    size = SIZE,
                ),
            ),
            isQuiet = true,
        ),
        minimal = DeleteRequest(),
        hasRequired = false,
    ),
    ContractSample(
        serializer = DeleteResult.serializer(),
        full = DeleteResult(
            deleted = listOf(
                DeletedEntry(
                    key = KEY,
                    versionId = VersionId.parse("v1"),
                    isDeleteMarker = true,
                    deleteMarkerVersionId = VersionId.parse("v1"),
                ),
            ),
            errors = listOf(
                DeleteErrorEntry(
                    key = KEY,
                    versionId = VersionId.parse("v1"),
                    code = TEXT,
                    message = TEXT,
                ),
            ),
        ),
        minimal = DeleteResult(),
        hasRequired = false,
    ),
    ContractSample(
        serializer = DeletedEntry.serializer(),
        full = DeletedEntry(
            key = KEY,
            versionId = VersionId.parse("v1"),
            isDeleteMarker = true,
            deleteMarkerVersionId = VersionId.parse("v1"),
        ),
        minimal = DeletedEntry(),
        hasRequired = false,
    ),
    ContractSample(
        serializer = ObjectIdentifier.serializer(),
        full = ObjectIdentifier(
            key = KEY,
            versionId = VersionId.parse("v1"),
            eTag = ETag.parse("e1"),
            lastModifiedTime = MOMENT,
            size = SIZE,
        ),
        minimal = ObjectIdentifier(
            key = KEY,
        ),
        hasRequired = true,
    ),
    ContractSample(
        serializer = EncryptionConfiguration.serializer(),
        full = EncryptionConfiguration(
            rules = listOf(
                EncryptionRule(
                    applyServerSideEncryptionByDefault = EncryptionDefault(
                        sseAlgorithm = EncryptionAlgorithm.Kms,
                        kmsMasterKeyId = TEXT,
                    ),
                    isBucketKeyEnabled = true,
                ),
            ),
        ),
        minimal = EncryptionConfiguration(),
        hasRequired = false,
    ),
    ContractSample(
        serializer = EncryptionDefault.serializer(),
        full = EncryptionDefault(
            sseAlgorithm = EncryptionAlgorithm.Kms,
            kmsMasterKeyId = TEXT,
        ),
        minimal = EncryptionDefault(
            sseAlgorithm = EncryptionAlgorithm.Kms,
        ),
        hasRequired = true,
    ),
    ContractSample(
        serializer = EncryptionRule.serializer(),
        full = EncryptionRule(
            applyServerSideEncryptionByDefault = EncryptionDefault(
                sseAlgorithm = EncryptionAlgorithm.Kms,
                kmsMasterKeyId = TEXT,
            ),
            isBucketKeyEnabled = true,
        ),
        minimal = EncryptionRule(),
        hasRequired = false,
    ),
    ContractSample(
        serializer = ErrorBody.serializer(),
        full = ErrorBody(
            code = TEXT,
            message = TEXT,
            resource = TEXT,
            requestId = TEXT,
            hostId = TEXT,
            region = TEXT,
            endpoint = TEXT,
            bucket = TEXT,
        ),
        minimal = ErrorBody(),
        hasRequired = false,
    ),
    ContractSample(
        serializer = InventoryBucketDestination.serializer(),
        full = InventoryBucketDestination(
            accountId = TEXT,
            bucket = TEXT,
            format = InventoryFormat.Csv,
            prefix = TEXT,
        ),
        minimal = InventoryBucketDestination(
            bucket = TEXT,
            format = InventoryFormat.Csv,
        ),
        hasRequired = true,
    ),
    ContractSample(
        serializer = InventoryConfiguration.serializer(),
        full = InventoryConfiguration(
            id = TEXT,
            isEnabled = true,
            destination = InventoryDestination(
                bucketDestination = InventoryBucketDestination(
                    accountId = TEXT,
                    bucket = TEXT,
                    format = InventoryFormat.Csv,
                    prefix = TEXT,
                ),
            ),
            filter = InventoryFilter(
                prefix = TEXT,
            ),
            includedObjectVersions = TEXT,
            optionalFields = listOf(TEXT),
            schedule = InventorySchedule(
                frequency = Frequency.Daily,
            ),
        ),
        minimal = InventoryConfiguration(
            id = TEXT,
            isEnabled = true,
            destination = InventoryDestination(
                bucketDestination = InventoryBucketDestination(
                    bucket = TEXT,
                    format = InventoryFormat.Csv,
                ),
            ),
            includedObjectVersions = TEXT,
            schedule = InventorySchedule(
                frequency = Frequency.Daily,
            ),
        ),
        hasRequired = true,
    ),
    ContractSample(
        serializer = InventoryDestination.serializer(),
        full = InventoryDestination(
            bucketDestination = InventoryBucketDestination(
                accountId = TEXT,
                bucket = TEXT,
                format = InventoryFormat.Csv,
                prefix = TEXT,
            ),
        ),
        minimal = InventoryDestination(
            bucketDestination = InventoryBucketDestination(
                bucket = TEXT,
                format = InventoryFormat.Csv,
            ),
        ),
        hasRequired = true,
    ),
    ContractSample(
        serializer = InventoryFilter.serializer(),
        full = InventoryFilter(
            prefix = TEXT,
        ),
        minimal = InventoryFilter(
            prefix = TEXT,
        ),
        hasRequired = true,
    ),
    ContractSample(
        serializer = InventoryListing.serializer(),
        full = InventoryListing(
            configurations = listOf(
                InventoryConfiguration(
                    id = TEXT,
                    isEnabled = true,
                    destination = InventoryDestination(
                        bucketDestination = InventoryBucketDestination(
                            accountId = TEXT,
                            bucket = TEXT,
                            format = InventoryFormat.Csv,
                            prefix = TEXT,
                        ),
                    ),
                    filter = InventoryFilter(
                        prefix = TEXT,
                    ),
                    includedObjectVersions = TEXT,
                    optionalFields = listOf(TEXT),
                    schedule = InventorySchedule(
                        frequency = Frequency.Daily,
                    ),
                ),
            ),
            isTruncated = true,
            continuationToken = TEXT,
            nextContinuationToken = TEXT,
        ),
        minimal = InventoryListing(),
        hasRequired = false,
    ),
    ContractSample(
        serializer = InventorySchedule.serializer(),
        full = InventorySchedule(
            frequency = Frequency.Daily,
        ),
        minimal = InventorySchedule(
            frequency = Frequency.Daily,
        ),
        hasRequired = true,
    ),
    ContractSample(
        serializer = AbortIncompleteMultipartUpload.serializer(),
        full = AbortIncompleteMultipartUpload(
            daysAfterInitiation = NUMBER,
        ),
        minimal = AbortIncompleteMultipartUpload(
            daysAfterInitiation = NUMBER,
        ),
        hasRequired = true,
    ),
    ContractSample(
        serializer = Expiration.serializer(),
        full = Expiration(
            date = MOMENT,
            days = NUMBER,
            isExpiredObjectDeleteMarkerRemoved = true,
        ),
        minimal = Expiration(),
        hasRequired = false,
    ),
    ContractSample(
        serializer = LifecycleConfiguration.serializer(),
        full = LifecycleConfiguration(
            rules = listOf(
                LifecycleRule(
                    id = TEXT,
                    prefix = TEXT,
                    filter = RuleFilter(
                        prefix = TEXT,
                        tag = Tag(
                            key = TEXT,
                            value = TEXT,
                        ),
                        objectSizeGreaterThan = SIZE,
                        objectSizeLessThan = SIZE,
                        accessPointArn = TEXT,
                        and = RuleFilterAnd(
                            prefix = TEXT,
                            tags = listOf(
                                Tag(
                                    key = TEXT,
                                    value = TEXT,
                                ),
                            ),
                            objectSizeGreaterThan = SIZE,
                            objectSizeLessThan = SIZE,
                            accessPointArn = TEXT,
                        ),
                    ),
                    status = RuleStatus.Enabled,
                    expiration = Expiration(
                        date = MOMENT,
                        days = NUMBER,
                        isExpiredObjectDeleteMarkerRemoved = true,
                    ),
                    transitions = listOf(
                        Transition(
                            date = MOMENT,
                            days = NUMBER,
                            storageClass = StorageClass.Standard,
                        ),
                    ),
                    noncurrentVersionTransitions = listOf(
                        NoncurrentVersionTransition(
                            noncurrentDays = NUMBER,
                            newerNoncurrentVersions = NUMBER,
                            storageClass = StorageClass.Standard,
                        ),
                    ),
                    noncurrentVersionExpiration = NoncurrentVersionExpiration(
                        noncurrentDays = NUMBER,
                        newerNoncurrentVersions = NUMBER,
                    ),
                    abortIncompleteMultipartUpload = AbortIncompleteMultipartUpload(
                        daysAfterInitiation = NUMBER,
                    ),
                ),
            ),
        ),
        minimal = LifecycleConfiguration(),
        hasRequired = false,
    ),
    ContractSample(
        serializer = LifecycleRule.serializer(),
        full = LifecycleRule(
            id = TEXT,
            prefix = TEXT,
            filter = RuleFilter(
                prefix = TEXT,
                tag = Tag(
                    key = TEXT,
                    value = TEXT,
                ),
                objectSizeGreaterThan = SIZE,
                objectSizeLessThan = SIZE,
                accessPointArn = TEXT,
                and = RuleFilterAnd(
                    prefix = TEXT,
                    tags = listOf(
                        Tag(
                            key = TEXT,
                            value = TEXT,
                        ),
                    ),
                    objectSizeGreaterThan = SIZE,
                    objectSizeLessThan = SIZE,
                    accessPointArn = TEXT,
                ),
            ),
            status = RuleStatus.Enabled,
            expiration = Expiration(
                date = MOMENT,
                days = NUMBER,
                isExpiredObjectDeleteMarkerRemoved = true,
            ),
            transitions = listOf(
                Transition(
                    date = MOMENT,
                    days = NUMBER,
                    storageClass = StorageClass.Standard,
                ),
            ),
            noncurrentVersionTransitions = listOf(
                NoncurrentVersionTransition(
                    noncurrentDays = NUMBER,
                    newerNoncurrentVersions = NUMBER,
                    storageClass = StorageClass.Standard,
                ),
            ),
            noncurrentVersionExpiration = NoncurrentVersionExpiration(
                noncurrentDays = NUMBER,
                newerNoncurrentVersions = NUMBER,
            ),
            abortIncompleteMultipartUpload = AbortIncompleteMultipartUpload(
                daysAfterInitiation = NUMBER,
            ),
        ),
        minimal = LifecycleRule(
            status = RuleStatus.Enabled,
        ),
        hasRequired = true,
    ),
    ContractSample(
        serializer = NoncurrentVersionExpiration.serializer(),
        full = NoncurrentVersionExpiration(
            noncurrentDays = NUMBER,
            newerNoncurrentVersions = NUMBER,
        ),
        minimal = NoncurrentVersionExpiration(),
        hasRequired = false,
    ),
    ContractSample(
        serializer = NoncurrentVersionTransition.serializer(),
        full = NoncurrentVersionTransition(
            noncurrentDays = NUMBER,
            newerNoncurrentVersions = NUMBER,
            storageClass = StorageClass.Standard,
        ),
        minimal = NoncurrentVersionTransition(
            storageClass = StorageClass.Standard,
        ),
        hasRequired = true,
    ),
    ContractSample(
        serializer = Transition.serializer(),
        full = Transition(
            date = MOMENT,
            days = NUMBER,
            storageClass = StorageClass.Standard,
        ),
        minimal = Transition(
            storageClass = StorageClass.Standard,
        ),
        hasRequired = true,
    ),
    ContractSample(
        serializer = CommonPrefix.serializer(),
        full = CommonPrefix(
            prefix = TEXT,
        ),
        minimal = CommonPrefix(
            prefix = TEXT,
        ),
        hasRequired = true,
    ),
    ContractSample(
        serializer = DeleteMarkerEntry.serializer(),
        full = DeleteMarkerEntry(
            key = KEY,
            versionId = VersionId.parse("v1"),
            isLatest = true,
            lastModified = MOMENT,
            owner = Owner(
                id = TEXT,
                displayName = TEXT,
            ),
        ),
        minimal = DeleteMarkerEntry(
            key = KEY,
            versionId = VersionId.parse("v1"),
            isLatest = true,
            lastModified = MOMENT,
        ),
        hasRequired = true,
    ),
    ContractSample(
        serializer = ObjectListing.serializer(),
        full = ObjectListing(
            name = BUCKET,
            prefix = TEXT,
            delimiter = TEXT,
            maxKeys = NUMBER,
            encodingType = TEXT,
            keyCount = NUMBER,
            isTruncated = true,
            marker = TEXT,
            nextMarker = TEXT,
            continuationToken = TEXT,
            nextContinuationToken = TEXT,
            startAfter = TEXT,
            contents = listOf(
                ObjectSummary(
                    key = KEY,
                    lastModified = MOMENT,
                    eTag = ETag.parse("e1"),
                    size = SIZE,
                    storageClass = StorageClass.Standard,
                    owner = Owner(
                        id = TEXT,
                        displayName = TEXT,
                    ),
                    checksumAlgorithms = listOf(TEXT),
                    checksumType = TEXT,
                    restoreStatus = RestoreStatus(
                        isRestoreInProgress = true,
                        restoreExpiryDate = MOMENT,
                    ),
                ),
            ),
            commonPrefixes = listOf(
                CommonPrefix(
                    prefix = TEXT,
                ),
            ),
        ),
        minimal = ObjectListing(
            name = BUCKET,
        ),
        hasRequired = true,
    ),
    ContractSample(
        serializer = ObjectSummary.serializer(),
        full = ObjectSummary(
            key = KEY,
            lastModified = MOMENT,
            eTag = ETag.parse("e1"),
            size = SIZE,
            storageClass = StorageClass.Standard,
            owner = Owner(
                id = TEXT,
                displayName = TEXT,
            ),
            checksumAlgorithms = listOf(TEXT),
            checksumType = TEXT,
            restoreStatus = RestoreStatus(
                isRestoreInProgress = true,
                restoreExpiryDate = MOMENT,
            ),
        ),
        minimal = ObjectSummary(
            key = KEY,
            lastModified = MOMENT,
            size = SIZE,
        ),
        hasRequired = true,
    ),
    ContractSample(
        serializer = ObjectVersion.serializer(),
        full = ObjectVersion(
            key = KEY,
            versionId = VersionId.parse("v1"),
            isLatest = true,
            lastModified = MOMENT,
            eTag = ETag.parse("e1"),
            size = SIZE,
            storageClass = StorageClass.Standard,
            owner = Owner(
                id = TEXT,
                displayName = TEXT,
            ),
            checksumAlgorithms = listOf(TEXT),
            checksumType = TEXT,
            restoreStatus = RestoreStatus(
                isRestoreInProgress = true,
                restoreExpiryDate = MOMENT,
            ),
        ),
        minimal = ObjectVersion(
            key = KEY,
            versionId = VersionId.parse("v1"),
            isLatest = true,
            lastModified = MOMENT,
        ),
        hasRequired = true,
    ),
    ContractSample(
        serializer = RestoreStatus.serializer(),
        full = RestoreStatus(
            isRestoreInProgress = true,
            restoreExpiryDate = MOMENT,
        ),
        minimal = RestoreStatus(),
        hasRequired = false,
    ),
    ContractSample(
        serializer = VersionListing.serializer(),
        full = VersionListing(
            name = BUCKET,
            prefix = TEXT,
            keyMarker = TEXT,
            versionIdMarker = TEXT,
            nextKeyMarker = TEXT,
            nextVersionIdMarker = TEXT,
            maxKeys = NUMBER,
            delimiter = TEXT,
            isTruncated = true,
            encodingType = TEXT,
            versions = listOf(
                ObjectVersion(
                    key = KEY,
                    versionId = VersionId.parse("v1"),
                    isLatest = true,
                    lastModified = MOMENT,
                    eTag = ETag.parse("e1"),
                    size = SIZE,
                    storageClass = StorageClass.Standard,
                    owner = Owner(
                        id = TEXT,
                        displayName = TEXT,
                    ),
                    checksumAlgorithms = listOf(TEXT),
                    checksumType = TEXT,
                    restoreStatus = RestoreStatus(
                        isRestoreInProgress = true,
                        restoreExpiryDate = MOMENT,
                    ),
                ),
            ),
            deleteMarkers = listOf(
                DeleteMarkerEntry(
                    key = KEY,
                    versionId = VersionId.parse("v1"),
                    isLatest = true,
                    lastModified = MOMENT,
                    owner = Owner(
                        id = TEXT,
                        displayName = TEXT,
                    ),
                ),
            ),
            commonPrefixes = listOf(
                CommonPrefix(
                    prefix = TEXT,
                ),
            ),
        ),
        minimal = VersionListing(
            name = BUCKET,
        ),
        hasRequired = true,
    ),
    ContractSample(
        serializer = DefaultRetention.serializer(),
        full = DefaultRetention(
            mode = RetentionMode.Governance,
            days = NUMBER,
            years = NUMBER,
        ),
        minimal = DefaultRetention(),
        hasRequired = false,
    ),
    ContractSample(
        serializer = LegalHold.serializer(),
        full = LegalHold(
            status = LegalHoldStatus.On,
        ),
        minimal = LegalHold(
            status = LegalHoldStatus.On,
        ),
        hasRequired = true,
    ),
    ContractSample(
        serializer = ObjectLockConfiguration.serializer(),
        full = ObjectLockConfiguration(
            objectLockEnabled = RuleStatus.Enabled,
            rule = ObjectLockRule(
                defaultRetention = DefaultRetention(
                    mode = RetentionMode.Governance,
                    days = NUMBER,
                    years = NUMBER,
                ),
            ),
        ),
        minimal = ObjectLockConfiguration(),
        hasRequired = false,
    ),
    ContractSample(
        serializer = ObjectLockRule.serializer(),
        full = ObjectLockRule(
            defaultRetention = DefaultRetention(
                mode = RetentionMode.Governance,
                days = NUMBER,
                years = NUMBER,
            ),
        ),
        minimal = ObjectLockRule(),
        hasRequired = false,
    ),
    ContractSample(
        serializer = ObjectRetention.serializer(),
        full = ObjectRetention(
            mode = RetentionMode.Governance,
            retainUntilDate = MOMENT,
        ),
        minimal = ObjectRetention(),
        hasRequired = false,
    ),
    ContractSample(
        serializer = LoggingEnabled.serializer(),
        full = LoggingEnabled(
            targetBucket = TEXT,
            targetPrefix = TEXT,
            targetGrants = listOf(
                Grant(
                    grantee = Grantee.CanonicalUser(id = TEXT, displayName = TEXT),
                    permission = Permission.Read,
                ),
            ),
        ),
        minimal = LoggingEnabled(
            targetBucket = TEXT,
            targetPrefix = TEXT,
        ),
        hasRequired = true,
    ),
    ContractSample(
        serializer = LoggingStatus.serializer(),
        full = LoggingStatus(
            loggingEnabled = LoggingEnabled(
                targetBucket = TEXT,
                targetPrefix = TEXT,
                targetGrants = listOf(
                    Grant(
                        grantee = Grantee.CanonicalUser(id = TEXT, displayName = TEXT),
                        permission = Permission.Read,
                    ),
                ),
            ),
        ),
        minimal = LoggingStatus(),
        hasRequired = false,
    ),
    ContractSample(
        serializer = MetricsConfiguration.serializer(),
        full = MetricsConfiguration(
            id = TEXT,
            filter = RuleFilter(
                prefix = TEXT,
                tag = Tag(
                    key = TEXT,
                    value = TEXT,
                ),
                objectSizeGreaterThan = SIZE,
                objectSizeLessThan = SIZE,
                accessPointArn = TEXT,
                and = RuleFilterAnd(
                    prefix = TEXT,
                    tags = listOf(
                        Tag(
                            key = TEXT,
                            value = TEXT,
                        ),
                    ),
                    objectSizeGreaterThan = SIZE,
                    objectSizeLessThan = SIZE,
                    accessPointArn = TEXT,
                ),
            ),
        ),
        minimal = MetricsConfiguration(
            id = TEXT,
        ),
        hasRequired = true,
    ),
    ContractSample(
        serializer = MetricsListing.serializer(),
        full = MetricsListing(
            configurations = listOf(
                MetricsConfiguration(
                    id = TEXT,
                    filter = RuleFilter(
                        prefix = TEXT,
                        tag = Tag(
                            key = TEXT,
                            value = TEXT,
                        ),
                        objectSizeGreaterThan = SIZE,
                        objectSizeLessThan = SIZE,
                        accessPointArn = TEXT,
                        and = RuleFilterAnd(
                            prefix = TEXT,
                            tags = listOf(
                                Tag(
                                    key = TEXT,
                                    value = TEXT,
                                ),
                            ),
                            objectSizeGreaterThan = SIZE,
                            objectSizeLessThan = SIZE,
                            accessPointArn = TEXT,
                        ),
                    ),
                ),
            ),
            isTruncated = true,
            continuationToken = TEXT,
            nextContinuationToken = TEXT,
        ),
        minimal = MetricsListing(),
        hasRequired = false,
    ),
    ContractSample(
        serializer = CompleteMultipartUpload.serializer(),
        full = CompleteMultipartUpload(
            parts = listOf(
                CompletedPart(
                    partNumber = NUMBER,
                    eTag = ETag.parse("e1"),
                    checksumCrc32 = TEXT,
                    checksumCrc32c = TEXT,
                    checksumCrc64Nvme = TEXT,
                    checksumSha1 = TEXT,
                    checksumSha256 = TEXT,
                ),
            ),
        ),
        minimal = CompleteMultipartUpload(),
        hasRequired = false,
    ),
    ContractSample(
        serializer = CompletedPart.serializer(),
        full = CompletedPart(
            partNumber = NUMBER,
            eTag = ETag.parse("e1"),
            checksumCrc32 = TEXT,
            checksumCrc32c = TEXT,
            checksumCrc64Nvme = TEXT,
            checksumSha1 = TEXT,
            checksumSha256 = TEXT,
        ),
        minimal = CompletedPart(
            partNumber = NUMBER,
            eTag = ETag.parse("e1"),
        ),
        hasRequired = true,
    ),
    ContractSample(
        serializer = CompletedUpload.serializer(),
        full = CompletedUpload(
            location = TEXT,
            bucket = BUCKET,
            key = KEY,
            eTag = ETag.parse("e1"),
            checksumCrc32 = TEXT,
            checksumCrc32c = TEXT,
            checksumCrc64Nvme = TEXT,
            checksumSha1 = TEXT,
            checksumSha256 = TEXT,
            checksumType = TEXT,
        ),
        minimal = CompletedUpload(),
        hasRequired = false,
    ),
    ContractSample(
        serializer = CopiedObject.serializer(),
        full = CopiedObject(
            eTag = ETag.parse("e1"),
            lastModified = MOMENT,
            checksumCrc32 = TEXT,
            checksumCrc32c = TEXT,
            checksumCrc64Nvme = TEXT,
            checksumSha1 = TEXT,
            checksumSha256 = TEXT,
            checksumType = TEXT,
        ),
        minimal = CopiedObject(),
        hasRequired = false,
    ),
    ContractSample(
        serializer = CopiedPart.serializer(),
        full = CopiedPart(
            eTag = ETag.parse("e1"),
            lastModified = MOMENT,
            checksumCrc32 = TEXT,
            checksumCrc32c = TEXT,
            checksumCrc64Nvme = TEXT,
            checksumSha1 = TEXT,
            checksumSha256 = TEXT,
        ),
        minimal = CopiedPart(),
        hasRequired = false,
    ),
    ContractSample(
        serializer = InitiatedUpload.serializer(),
        full = InitiatedUpload(
            bucket = BUCKET,
            key = KEY,
            uploadId = UploadId.parse("u1"),
        ),
        minimal = InitiatedUpload(
            bucket = BUCKET,
            key = KEY,
            uploadId = UploadId.parse("u1"),
        ),
        hasRequired = true,
    ),
    ContractSample(
        serializer = PartListing.serializer(),
        full = PartListing(
            bucket = BUCKET,
            key = KEY,
            uploadId = UploadId.parse("u1"),
            partNumberMarker = NUMBER,
            nextPartNumberMarker = NUMBER,
            maxParts = NUMBER,
            isTruncated = true,
            parts = listOf(
                PartSummary(
                    partNumber = NUMBER,
                    lastModified = MOMENT,
                    eTag = ETag.parse("e1"),
                    size = SIZE,
                    checksumCrc32 = TEXT,
                    checksumCrc32c = TEXT,
                    checksumCrc64Nvme = TEXT,
                    checksumSha1 = TEXT,
                    checksumSha256 = TEXT,
                ),
            ),
            initiator = Initiator(
                id = TEXT,
                displayName = TEXT,
            ),
            owner = Owner(
                id = TEXT,
                displayName = TEXT,
            ),
            storageClass = StorageClass.Standard,
            checksumAlgorithm = TEXT,
            checksumType = TEXT,
        ),
        minimal = PartListing(
            bucket = BUCKET,
            key = KEY,
            uploadId = UploadId.parse("u1"),
        ),
        hasRequired = true,
    ),
    ContractSample(
        serializer = PartSummary.serializer(),
        full = PartSummary(
            partNumber = NUMBER,
            lastModified = MOMENT,
            eTag = ETag.parse("e1"),
            size = SIZE,
            checksumCrc32 = TEXT,
            checksumCrc32c = TEXT,
            checksumCrc64Nvme = TEXT,
            checksumSha1 = TEXT,
            checksumSha256 = TEXT,
        ),
        minimal = PartSummary(
            partNumber = NUMBER,
            eTag = ETag.parse("e1"),
            size = SIZE,
        ),
        hasRequired = true,
    ),
    ContractSample(
        serializer = UploadListing.serializer(),
        full = UploadListing(
            bucket = BUCKET,
            keyMarker = TEXT,
            uploadIdMarker = TEXT,
            nextKeyMarker = TEXT,
            nextUploadIdMarker = TEXT,
            prefix = TEXT,
            delimiter = TEXT,
            maxUploads = NUMBER,
            isTruncated = true,
            encodingType = TEXT,
            uploads = listOf(
                UploadSummary(
                    key = KEY,
                    uploadId = UploadId.parse("u1"),
                    initiator = Initiator(
                        id = TEXT,
                        displayName = TEXT,
                    ),
                    owner = Owner(
                        id = TEXT,
                        displayName = TEXT,
                    ),
                    storageClass = StorageClass.Standard,
                    initiated = MOMENT,
                    checksumAlgorithm = TEXT,
                    checksumType = TEXT,
                ),
            ),
            commonPrefixes = listOf(
                CommonPrefix(
                    prefix = TEXT,
                ),
            ),
        ),
        minimal = UploadListing(
            bucket = BUCKET,
        ),
        hasRequired = true,
    ),
    ContractSample(
        serializer = UploadSummary.serializer(),
        full = UploadSummary(
            key = KEY,
            uploadId = UploadId.parse("u1"),
            initiator = Initiator(
                id = TEXT,
                displayName = TEXT,
            ),
            owner = Owner(
                id = TEXT,
                displayName = TEXT,
            ),
            storageClass = StorageClass.Standard,
            initiated = MOMENT,
            checksumAlgorithm = TEXT,
            checksumType = TEXT,
        ),
        minimal = UploadSummary(
            key = KEY,
            uploadId = UploadId.parse("u1"),
            initiated = MOMENT,
        ),
        hasRequired = true,
    ),
    ContractSample(
        serializer = FilterRule.serializer(),
        full = FilterRule(
            name = TEXT,
            value = TEXT,
        ),
        minimal = FilterRule(
            name = TEXT,
            value = TEXT,
        ),
        hasRequired = true,
    ),
    ContractSample(
        serializer = KeyFilter.serializer(),
        full = KeyFilter(
            rules = listOf(
                FilterRule(
                    name = TEXT,
                    value = TEXT,
                ),
            ),
        ),
        minimal = KeyFilter(),
        hasRequired = false,
    ),
    ContractSample(
        serializer = LambdaConfiguration.serializer(),
        full = LambdaConfiguration(
            id = TEXT,
            cloudFunction = TEXT,
            events = listOf(NotificationEvent.ObjectCreated),
            filter = NotificationFilter(
                key = KeyFilter(
                    rules = listOf(
                        FilterRule(
                            name = TEXT,
                            value = TEXT,
                        ),
                    ),
                ),
            ),
        ),
        minimal = LambdaConfiguration(
            cloudFunction = TEXT,
        ),
        hasRequired = true,
    ),
    ContractSample(
        serializer = NotificationConfiguration.serializer(),
        full = NotificationConfiguration(
            topicConfigurations = listOf(
                TopicConfiguration(
                    id = TEXT,
                    topic = TEXT,
                    events = listOf(NotificationEvent.ObjectCreated),
                    filter = NotificationFilter(
                        key = KeyFilter(
                            rules = listOf(
                                FilterRule(
                                    name = TEXT,
                                    value = TEXT,
                                ),
                            ),
                        ),
                    ),
                ),
            ),
            queueConfigurations = listOf(
                QueueConfiguration(
                    id = TEXT,
                    queue = TEXT,
                    events = listOf(NotificationEvent.ObjectCreated),
                    filter = NotificationFilter(
                        key = KeyFilter(
                            rules = listOf(
                                FilterRule(
                                    name = TEXT,
                                    value = TEXT,
                                ),
                            ),
                        ),
                    ),
                ),
            ),
            lambdaConfigurations = listOf(
                LambdaConfiguration(
                    id = TEXT,
                    cloudFunction = TEXT,
                    events = listOf(NotificationEvent.ObjectCreated),
                    filter = NotificationFilter(
                        key = KeyFilter(
                            rules = listOf(
                                FilterRule(
                                    name = TEXT,
                                    value = TEXT,
                                ),
                            ),
                        ),
                    ),
                ),
            ),
            eventBridgeConfiguration = EventBridgeConfiguration,
        ),
        minimal = NotificationConfiguration(),
        hasRequired = false,
    ),
    ContractSample(
        serializer = NotificationFilter.serializer(),
        full = NotificationFilter(
            key = KeyFilter(
                rules = listOf(
                    FilterRule(
                        name = TEXT,
                        value = TEXT,
                    ),
                ),
            ),
        ),
        minimal = NotificationFilter(),
        hasRequired = false,
    ),
    ContractSample(
        serializer = QueueConfiguration.serializer(),
        full = QueueConfiguration(
            id = TEXT,
            queue = TEXT,
            events = listOf(NotificationEvent.ObjectCreated),
            filter = NotificationFilter(
                key = KeyFilter(
                    rules = listOf(
                        FilterRule(
                            name = TEXT,
                            value = TEXT,
                        ),
                    ),
                ),
            ),
        ),
        minimal = QueueConfiguration(
            queue = TEXT,
        ),
        hasRequired = true,
    ),
    ContractSample(
        serializer = TopicConfiguration.serializer(),
        full = TopicConfiguration(
            id = TEXT,
            topic = TEXT,
            events = listOf(NotificationEvent.ObjectCreated),
            filter = NotificationFilter(
                key = KeyFilter(
                    rules = listOf(
                        FilterRule(
                            name = TEXT,
                            value = TEXT,
                        ),
                    ),
                ),
            ),
        ),
        minimal = TopicConfiguration(
            topic = TEXT,
        ),
        hasRequired = true,
    ),
    ContractSample(
        serializer = RequestPaymentConfiguration.serializer(),
        full = RequestPaymentConfiguration(
            payer = Payer.Requester,
        ),
        minimal = RequestPaymentConfiguration(
            payer = Payer.Requester,
        ),
        hasRequired = true,
    ),
    ContractSample(
        serializer = AccessControlTranslation.serializer(),
        full = AccessControlTranslation(
            owner = TEXT,
        ),
        minimal = AccessControlTranslation(
            owner = TEXT,
        ),
        hasRequired = true,
    ),
    ContractSample(
        serializer = ReplicaEncryption.serializer(),
        full = ReplicaEncryption(
            replicaKmsKeyId = TEXT,
        ),
        minimal = ReplicaEncryption(),
        hasRequired = false,
    ),
    ContractSample(
        serializer = ReplicationConfiguration.serializer(),
        full = ReplicationConfiguration(
            role = TEXT,
            rules = listOf(
                ReplicationRule(
                    id = TEXT,
                    priority = NUMBER,
                    prefix = TEXT,
                    filter = RuleFilter(
                        prefix = TEXT,
                        tag = Tag(
                            key = TEXT,
                            value = TEXT,
                        ),
                        objectSizeGreaterThan = SIZE,
                        objectSizeLessThan = SIZE,
                        accessPointArn = TEXT,
                        and = RuleFilterAnd(
                            prefix = TEXT,
                            tags = listOf(
                                Tag(
                                    key = TEXT,
                                    value = TEXT,
                                ),
                            ),
                            objectSizeGreaterThan = SIZE,
                            objectSizeLessThan = SIZE,
                            accessPointArn = TEXT,
                        ),
                    ),
                    status = RuleStatus.Enabled,
                    sourceSelectionCriteria = SourceSelectionCriteria(
                        sseKmsEncryptedObjects = Status(
                            status = RuleStatus.Enabled,
                        ),
                        replicaModifications = Status(
                            status = RuleStatus.Enabled,
                        ),
                    ),
                    existingObjectReplication = Status(
                        status = RuleStatus.Enabled,
                    ),
                    destination = ReplicationDestination(
                        bucket = TEXT,
                        account = TEXT,
                        storageClass = StorageClass.Standard,
                        accessControlTranslation = AccessControlTranslation(
                            owner = TEXT,
                        ),
                        encryptionConfiguration = ReplicaEncryption(
                            replicaKmsKeyId = TEXT,
                        ),
                        replicationTime = ReplicationTime(
                            status = RuleStatus.Enabled,
                            time = ReplicationMinutes(
                                minutes = NUMBER,
                            ),
                        ),
                        metrics = ReplicationMetrics(
                            status = RuleStatus.Enabled,
                            eventThreshold = ReplicationMinutes(
                                minutes = NUMBER,
                            ),
                        ),
                    ),
                    deleteMarkerReplication = Status(
                        status = RuleStatus.Enabled,
                    ),
                ),
            ),
        ),
        minimal = ReplicationConfiguration(
            role = TEXT,
        ),
        hasRequired = true,
    ),
    ContractSample(
        serializer = ReplicationDestination.serializer(),
        full = ReplicationDestination(
            bucket = TEXT,
            account = TEXT,
            storageClass = StorageClass.Standard,
            accessControlTranslation = AccessControlTranslation(
                owner = TEXT,
            ),
            encryptionConfiguration = ReplicaEncryption(
                replicaKmsKeyId = TEXT,
            ),
            replicationTime = ReplicationTime(
                status = RuleStatus.Enabled,
                time = ReplicationMinutes(
                    minutes = NUMBER,
                ),
            ),
            metrics = ReplicationMetrics(
                status = RuleStatus.Enabled,
                eventThreshold = ReplicationMinutes(
                    minutes = NUMBER,
                ),
            ),
        ),
        minimal = ReplicationDestination(
            bucket = TEXT,
        ),
        hasRequired = true,
    ),
    ContractSample(
        serializer = ReplicationMetrics.serializer(),
        full = ReplicationMetrics(
            status = RuleStatus.Enabled,
            eventThreshold = ReplicationMinutes(
                minutes = NUMBER,
            ),
        ),
        minimal = ReplicationMetrics(
            status = RuleStatus.Enabled,
        ),
        hasRequired = true,
    ),
    ContractSample(
        serializer = ReplicationMinutes.serializer(),
        full = ReplicationMinutes(
            minutes = NUMBER,
        ),
        minimal = ReplicationMinutes(
            minutes = NUMBER,
        ),
        hasRequired = true,
    ),
    ContractSample(
        serializer = ReplicationRule.serializer(),
        full = ReplicationRule(
            id = TEXT,
            priority = NUMBER,
            prefix = TEXT,
            filter = RuleFilter(
                prefix = TEXT,
                tag = Tag(
                    key = TEXT,
                    value = TEXT,
                ),
                objectSizeGreaterThan = SIZE,
                objectSizeLessThan = SIZE,
                accessPointArn = TEXT,
                and = RuleFilterAnd(
                    prefix = TEXT,
                    tags = listOf(
                        Tag(
                            key = TEXT,
                            value = TEXT,
                        ),
                    ),
                    objectSizeGreaterThan = SIZE,
                    objectSizeLessThan = SIZE,
                    accessPointArn = TEXT,
                ),
            ),
            status = RuleStatus.Enabled,
            sourceSelectionCriteria = SourceSelectionCriteria(
                sseKmsEncryptedObjects = Status(
                    status = RuleStatus.Enabled,
                ),
                replicaModifications = Status(
                    status = RuleStatus.Enabled,
                ),
            ),
            existingObjectReplication = Status(
                status = RuleStatus.Enabled,
            ),
            destination = ReplicationDestination(
                bucket = TEXT,
                account = TEXT,
                storageClass = StorageClass.Standard,
                accessControlTranslation = AccessControlTranslation(
                    owner = TEXT,
                ),
                encryptionConfiguration = ReplicaEncryption(
                    replicaKmsKeyId = TEXT,
                ),
                replicationTime = ReplicationTime(
                    status = RuleStatus.Enabled,
                    time = ReplicationMinutes(
                        minutes = NUMBER,
                    ),
                ),
                metrics = ReplicationMetrics(
                    status = RuleStatus.Enabled,
                    eventThreshold = ReplicationMinutes(
                        minutes = NUMBER,
                    ),
                ),
            ),
            deleteMarkerReplication = Status(
                status = RuleStatus.Enabled,
            ),
        ),
        minimal = ReplicationRule(
            status = RuleStatus.Enabled,
            destination = ReplicationDestination(
                bucket = TEXT,
            ),
        ),
        hasRequired = true,
    ),
    ContractSample(
        serializer = ReplicationTime.serializer(),
        full = ReplicationTime(
            status = RuleStatus.Enabled,
            time = ReplicationMinutes(
                minutes = NUMBER,
            ),
        ),
        minimal = ReplicationTime(
            status = RuleStatus.Enabled,
            time = ReplicationMinutes(
                minutes = NUMBER,
            ),
        ),
        hasRequired = true,
    ),
    ContractSample(
        serializer = SourceSelectionCriteria.serializer(),
        full = SourceSelectionCriteria(
            sseKmsEncryptedObjects = Status(
                status = RuleStatus.Enabled,
            ),
            replicaModifications = Status(
                status = RuleStatus.Enabled,
            ),
        ),
        minimal = SourceSelectionCriteria(),
        hasRequired = false,
    ),
    ContractSample(
        serializer = GlacierJobParameters.serializer(),
        full = GlacierJobParameters(
            tier = RetrievalTier.Bulk,
        ),
        minimal = GlacierJobParameters(
            tier = RetrievalTier.Bulk,
        ),
        hasRequired = true,
    ),
    ContractSample(
        serializer = RestoreRequest.serializer(),
        full = RestoreRequest(
            days = NUMBER,
            glacierJobParameters = GlacierJobParameters(
                tier = RetrievalTier.Bulk,
            ),
            type = TEXT,
            tier = RetrievalTier.Bulk,
            description = TEXT,
        ),
        minimal = RestoreRequest(),
        hasRequired = false,
    ),
    ContractSample(
        serializer = CsvInput.serializer(),
        full = CsvInput(
            fileHeaderInfo = TEXT,
            comments = TEXT,
            quoteEscapeCharacter = TEXT,
            recordDelimiter = TEXT,
            fieldDelimiter = TEXT,
            quoteCharacter = TEXT,
            isQuotedRecordDelimiterAllowed = true,
        ),
        minimal = CsvInput(),
        hasRequired = false,
    ),
    ContractSample(
        serializer = CsvOutput.serializer(),
        full = CsvOutput(
            quoteFields = TEXT,
            quoteEscapeCharacter = TEXT,
            recordDelimiter = TEXT,
            fieldDelimiter = TEXT,
            quoteCharacter = TEXT,
        ),
        minimal = CsvOutput(),
        hasRequired = false,
    ),
    ContractSample(
        serializer = InputSerialization.serializer(),
        full = InputSerialization(
            compressionType = TEXT,
            csv = CsvInput(
                fileHeaderInfo = TEXT,
                comments = TEXT,
                quoteEscapeCharacter = TEXT,
                recordDelimiter = TEXT,
                fieldDelimiter = TEXT,
                quoteCharacter = TEXT,
                isQuotedRecordDelimiterAllowed = true,
            ),
            json = JsonInput(
                type = TEXT,
            ),
            parquet = ParquetInput,
        ),
        minimal = InputSerialization(),
        hasRequired = false,
    ),
    ContractSample(
        serializer = JsonInput.serializer(),
        full = JsonInput(
            type = TEXT,
        ),
        minimal = JsonInput(),
        hasRequired = false,
    ),
    ContractSample(
        serializer = JsonOutput.serializer(),
        full = JsonOutput(
            recordDelimiter = TEXT,
        ),
        minimal = JsonOutput(),
        hasRequired = false,
    ),
    ContractSample(
        serializer = OutputSerialization.serializer(),
        full = OutputSerialization(
            csv = CsvOutput(
                quoteFields = TEXT,
                quoteEscapeCharacter = TEXT,
                recordDelimiter = TEXT,
                fieldDelimiter = TEXT,
                quoteCharacter = TEXT,
            ),
            json = JsonOutput(
                recordDelimiter = TEXT,
            ),
        ),
        minimal = OutputSerialization(),
        hasRequired = false,
    ),
    ContractSample(
        serializer = RequestProgress.serializer(),
        full = RequestProgress(
            isEnabled = true,
        ),
        minimal = RequestProgress(
            isEnabled = true,
        ),
        hasRequired = true,
    ),
    ContractSample(
        serializer = ScanRange.serializer(),
        full = ScanRange(
            start = SIZE,
            end = SIZE,
        ),
        minimal = ScanRange(),
        hasRequired = false,
    ),
    ContractSample(
        serializer = SelectRequest.serializer(),
        full = SelectRequest(
            expression = TEXT,
            expressionType = TEXT,
            requestProgress = RequestProgress(
                isEnabled = true,
            ),
            inputSerialization = InputSerialization(
                compressionType = TEXT,
                csv = CsvInput(
                    fileHeaderInfo = TEXT,
                    comments = TEXT,
                    quoteEscapeCharacter = TEXT,
                    recordDelimiter = TEXT,
                    fieldDelimiter = TEXT,
                    quoteCharacter = TEXT,
                    isQuotedRecordDelimiterAllowed = true,
                ),
                json = JsonInput(
                    type = TEXT,
                ),
                parquet = ParquetInput,
            ),
            outputSerialization = OutputSerialization(
                csv = CsvOutput(
                    quoteFields = TEXT,
                    quoteEscapeCharacter = TEXT,
                    recordDelimiter = TEXT,
                    fieldDelimiter = TEXT,
                    quoteCharacter = TEXT,
                ),
                json = JsonOutput(
                    recordDelimiter = TEXT,
                ),
            ),
            scanRange = ScanRange(
                start = SIZE,
                end = SIZE,
            ),
        ),
        minimal = SelectRequest(
            expression = TEXT,
            expressionType = TEXT,
            inputSerialization = InputSerialization(),
            outputSerialization = OutputSerialization(),
        ),
        hasRequired = true,
    ),
    ContractSample(
        serializer = SessionCredentials.serializer(),
        full = SessionCredentials(
            sessionToken = TEXT,
            secretAccessKey = TEXT,
            accessKeyId = TEXT,
            expiration = MOMENT,
        ),
        minimal = SessionCredentials(
            sessionToken = TEXT,
            secretAccessKey = TEXT,
            accessKeyId = TEXT,
            expiration = MOMENT,
        ),
        hasRequired = true,
    ),
    ContractSample(
        serializer = SessionResult.serializer(),
        full = SessionResult(
            credentials = SessionCredentials(
                sessionToken = TEXT,
                secretAccessKey = TEXT,
                accessKeyId = TEXT,
                expiration = MOMENT,
            ),
        ),
        minimal = SessionResult(
            credentials = SessionCredentials(
                sessionToken = TEXT,
                secretAccessKey = TEXT,
                accessKeyId = TEXT,
                expiration = MOMENT,
            ),
        ),
        hasRequired = true,
    ),
    ContractSample(
        serializer = Tagging.serializer(),
        full = Tagging(
            tagSet = listOf(
                Tag(
                    key = TEXT,
                    value = TEXT,
                ),
            ),
        ),
        minimal = Tagging(),
        hasRequired = false,
    ),
    ContractSample(
        serializer = Tiering.serializer(),
        full = Tiering(
            days = NUMBER,
            accessTier = AccessTier.ArchiveAccess,
        ),
        minimal = Tiering(
            days = NUMBER,
            accessTier = AccessTier.ArchiveAccess,
        ),
        hasRequired = true,
    ),
    ContractSample(
        serializer = TieringConfiguration.serializer(),
        full = TieringConfiguration(
            id = TEXT,
            filter = RuleFilter(
                prefix = TEXT,
                tag = Tag(
                    key = TEXT,
                    value = TEXT,
                ),
                objectSizeGreaterThan = SIZE,
                objectSizeLessThan = SIZE,
                accessPointArn = TEXT,
                and = RuleFilterAnd(
                    prefix = TEXT,
                    tags = listOf(
                        Tag(
                            key = TEXT,
                            value = TEXT,
                        ),
                    ),
                    objectSizeGreaterThan = SIZE,
                    objectSizeLessThan = SIZE,
                    accessPointArn = TEXT,
                ),
            ),
            status = RuleStatus.Enabled,
            tierings = listOf(
                Tiering(
                    days = NUMBER,
                    accessTier = AccessTier.ArchiveAccess,
                ),
            ),
        ),
        minimal = TieringConfiguration(
            id = TEXT,
            status = RuleStatus.Enabled,
        ),
        hasRequired = true,
    ),
    ContractSample(
        serializer = TieringListing.serializer(),
        full = TieringListing(
            configurations = listOf(
                TieringConfiguration(
                    id = TEXT,
                    filter = RuleFilter(
                        prefix = TEXT,
                        tag = Tag(
                            key = TEXT,
                            value = TEXT,
                        ),
                        objectSizeGreaterThan = SIZE,
                        objectSizeLessThan = SIZE,
                        accessPointArn = TEXT,
                        and = RuleFilterAnd(
                            prefix = TEXT,
                            tags = listOf(
                                Tag(
                                    key = TEXT,
                                    value = TEXT,
                                ),
                            ),
                            objectSizeGreaterThan = SIZE,
                            objectSizeLessThan = SIZE,
                            accessPointArn = TEXT,
                        ),
                    ),
                    status = RuleStatus.Enabled,
                    tierings = listOf(
                        Tiering(
                            days = NUMBER,
                            accessTier = AccessTier.ArchiveAccess,
                        ),
                    ),
                ),
            ),
            isTruncated = true,
            continuationToken = TEXT,
            nextContinuationToken = TEXT,
        ),
        minimal = TieringListing(),
        hasRequired = false,
    ),
    ContractSample(
        serializer = VersioningConfiguration.serializer(),
        full = VersioningConfiguration(
            status = VersioningStatus.Enabled,
            mfaDelete = TEXT,
        ),
        minimal = VersioningConfiguration(),
        hasRequired = false,
    ),
    ContractSample(
        serializer = IndexDocument.serializer(),
        full = IndexDocument(
            suffix = TEXT,
        ),
        minimal = IndexDocument(
            suffix = TEXT,
        ),
        hasRequired = true,
    ),
    ContractSample(
        serializer = Redirect.serializer(),
        full = Redirect(
            hostName = TEXT,
            httpRedirectCode = TEXT,
            protocol = TEXT,
            replaceKeyPrefixWith = TEXT,
            replaceKeyWith = TEXT,
        ),
        minimal = Redirect(),
        hasRequired = false,
    ),
    ContractSample(
        serializer = RedirectAllRequestsTo.serializer(),
        full = RedirectAllRequestsTo(
            hostName = TEXT,
            protocol = TEXT,
        ),
        minimal = RedirectAllRequestsTo(
            hostName = TEXT,
        ),
        hasRequired = true,
    ),
    ContractSample(
        serializer = RoutingCondition.serializer(),
        full = RoutingCondition(
            httpErrorCodeReturnedEquals = TEXT,
            keyPrefixEquals = TEXT,
        ),
        minimal = RoutingCondition(),
        hasRequired = false,
    ),
    ContractSample(
        serializer = RoutingRule.serializer(),
        full = RoutingRule(
            condition = RoutingCondition(
                httpErrorCodeReturnedEquals = TEXT,
                keyPrefixEquals = TEXT,
            ),
            redirect = Redirect(
                hostName = TEXT,
                httpRedirectCode = TEXT,
                protocol = TEXT,
                replaceKeyPrefixWith = TEXT,
                replaceKeyWith = TEXT,
            ),
        ),
        minimal = RoutingRule(
            redirect = Redirect(),
        ),
        hasRequired = true,
    ),
    ContractSample(
        serializer = WebsiteConfiguration.serializer(),
        full = WebsiteConfiguration(
            errorDocument = WebsiteErrorDocument(
                key = TEXT,
            ),
            indexDocument = IndexDocument(
                suffix = TEXT,
            ),
            redirectAllRequestsTo = RedirectAllRequestsTo(
                hostName = TEXT,
                protocol = TEXT,
            ),
            routingRules = listOf(
                RoutingRule(
                    condition = RoutingCondition(
                        httpErrorCodeReturnedEquals = TEXT,
                        keyPrefixEquals = TEXT,
                    ),
                    redirect = Redirect(
                        hostName = TEXT,
                        httpRedirectCode = TEXT,
                        protocol = TEXT,
                        replaceKeyPrefixWith = TEXT,
                        replaceKeyWith = TEXT,
                    ),
                ),
            ),
        ),
        minimal = WebsiteConfiguration(),
        hasRequired = false,
    ),
    ContractSample(
        serializer = WebsiteErrorDocument.serializer(),
        full = WebsiteErrorDocument(
            key = TEXT,
        ),
        minimal = WebsiteErrorDocument(
            key = TEXT,
        ),
        hasRequired = true,
    ),
)

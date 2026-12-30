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

import com.davils.k3.client.bucket.BucketCreation
import com.davils.k3.client.fixture.granteeOf
import com.davils.k3.client.fixture.isNotFound
import com.davils.k3.client.fixture.isUnsupported
import com.davils.k3.client.fixture.service
import com.davils.k3.client.fixture.value
import com.davils.k3.client.fixture.withBucket
import com.davils.k3.core.contract.accelerate.AccelerateConfiguration
import com.davils.k3.core.contract.access.AccessControlPolicy
import com.davils.k3.core.contract.access.OwnershipControls
import com.davils.k3.core.contract.access.OwnershipRule
import com.davils.k3.core.contract.access.PolicyStatus
import com.davils.k3.core.contract.access.PublicAccessBlock
import com.davils.k3.core.contract.analytics.AnalyticsConfiguration
import com.davils.k3.core.contract.analytics.StorageClassAnalysis
import com.davils.k3.core.contract.common.RuleFilter
import com.davils.k3.core.contract.common.Tag
import com.davils.k3.core.contract.cors.CorsConfiguration
import com.davils.k3.core.contract.cors.CorsRule
import com.davils.k3.core.contract.encryption.EncryptionConfiguration
import com.davils.k3.core.contract.encryption.EncryptionDefault
import com.davils.k3.core.contract.encryption.EncryptionRule
import com.davils.k3.core.contract.lifecycle.Expiration
import com.davils.k3.core.contract.lifecycle.LifecycleConfiguration
import com.davils.k3.core.contract.lifecycle.LifecycleRule
import com.davils.k3.core.contract.lock.DefaultRetention
import com.davils.k3.core.contract.lock.ObjectLockConfiguration
import com.davils.k3.core.contract.lock.ObjectLockRule
import com.davils.k3.core.contract.logging.LoggingStatus
import com.davils.k3.core.contract.metadata.MetadataTableConfiguration
import com.davils.k3.core.contract.metadata.TablesDestination
import com.davils.k3.core.contract.metrics.MetricsConfiguration
import com.davils.k3.core.contract.notification.NotificationConfiguration
import com.davils.k3.core.contract.notification.QueueConfiguration
import com.davils.k3.core.contract.payment.RequestPaymentConfiguration
import com.davils.k3.core.contract.policy.BucketPolicy
import com.davils.k3.core.contract.policy.PolicyEffect
import com.davils.k3.core.contract.policy.PolicyPrincipal
import com.davils.k3.core.contract.policy.PolicyStatement
import com.davils.k3.core.contract.replication.ReplicationConfiguration
import com.davils.k3.core.contract.tagging.Tagging
import com.davils.k3.core.contract.versioning.VersioningConfiguration
import com.davils.k3.core.contract.website.IndexDocument
import com.davils.k3.core.contract.website.WebsiteConfiguration
import com.davils.k3.core.model.EncryptionAlgorithm
import com.davils.k3.core.model.NotificationEvent
import com.davils.k3.core.model.ObjectOwnership
import com.davils.k3.core.model.Payer
import com.davils.k3.core.model.RetentionMode
import com.davils.k3.core.model.RuleStatus
import com.davils.k3.core.model.VersioningStatus
import com.davils.k3.fixture.server.Docker
import com.davils.kore.core.outcome.Outcome
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe

private const val ID: String = "everything"
private const val QUEUE: String = "arn:aws:sqs:us-east-1:1:queue"
private const val ROLE: String = "arn:aws:iam::1:role/replication"
private const val BAD_REQUEST: Int = 400

private val lifecycle = LifecycleConfiguration(
    listOf(
        LifecycleRule(
            id = "logs",
            filter = RuleFilter(prefix = "logs/"),
            status = RuleStatus.Enabled,
            expiration = Expiration(days = 30),
        ),
    ),
)

private val cors = CorsConfiguration(
    listOf(CorsRule(allowedMethods = listOf("GET"), allowedOrigins = listOf("https://k3.example"))),
)

private val encryption = EncryptionConfiguration(
    listOf(EncryptionRule(EncryptionDefault(sseAlgorithm = EncryptionAlgorithm.Aes256))),
)

private fun publicRead(bucket: String): BucketPolicy = BucketPolicy(
    listOf(
        PolicyStatement(
            effect = PolicyEffect.Allow,
            principal = PolicyPrincipal.Everyone,
            actions = listOf("s3:GetObject"),
            resources = listOf("arn:aws:s3:::$bucket/*"),
        ),
    ),
)

private suspend fun <T> Setting<T>.shouldRoundTrip(value: T) {
    put(value).value()
    get().value() shouldBe value
}

private suspend fun <T> RemovableSetting<T>.shouldRoundTripAndVanish(value: T) {
    shouldRoundTrip(value)
    delete().value()
    val after = get()
    (after as? Outcome.Success<T>)?.value shouldNotBe value
}

class BucketSettingsIntegrationTest : FunSpec({
    context("RustFS").config(enabledIf = { Docker.isAvailable }) {
        context("settings RustFS keeps") {
            test("enable versioning and read it back") {
                withBucket { _, bucket ->
                    val enabled = VersioningConfiguration(status = VersioningStatus.Enabled)

                    bucket.settings.storage.versioning
                        .put(enabled)
                        .value()

                    bucket.settings.storage.versioning
                        .get()
                        .value() shouldBe enabled
                }
            }

            test("write, read and remove lifecycle, CORS, encryption and tags") {
                withBucket { _, bucket ->
                    val settings = bucket.settings

                    settings.storage.lifecycle.shouldRoundTripAndVanish(lifecycle)
                    settings.delivery.cors.shouldRoundTripAndVanish(cors)
                    settings.storage.encryption.shouldRoundTripAndVanish(encryption)
                    settings.tagging.shouldRoundTripAndVanish(Tagging(listOf(Tag(key = "team", value = "net"))))
                }
            }

            test("write a policy as JSON, read it back and tell whether it makes the bucket public") {
                withBucket { _, bucket ->
                    val access = bucket.settings.access
                    val policy = publicRead(bucket.name.value)

                    access.policy.shouldRoundTrip(policy)
                    access.policyStatus.get().value() shouldBe PolicyStatus(isPublic = true)

                    access.policy.shouldRoundTripAndVanish(policy)
                    access.policyStatus.get().isNotFound() shouldBe true
                }
            }

            test("write, read and remove the public access block") {
                withBucket { _, bucket ->
                    val block = PublicAccessBlock(
                        arePublicAclsBlocked = true,
                        arePublicAclsIgnored = false,
                        isPublicPolicyBlocked = false,
                        arePublicBucketsRestricted = false,
                    )

                    bucket.settings.access.publicAccessBlock
                        .shouldRoundTripAndVanish(block)
                }
            }

            test("write and read the website, logging, acceleration and request payment") {
                withBucket { _, bucket ->
                    val delivery = bucket.settings.delivery

                    delivery.website.shouldRoundTrip(WebsiteConfiguration(indexDocument = IndexDocument("index.html")))
                    bucket.settings.insights.logging
                        .shouldRoundTrip(LoggingStatus())
                    delivery.accelerate.shouldRoundTrip(AccelerateConfiguration(VersioningStatus.Enabled))
                    delivery.requestPayment.shouldRoundTrip(RequestPaymentConfiguration(Payer.BucketOwner))
                }
            }

            test("give the object lock of a locked bucket a default retention") {
                withBucket(BucketCreation(isObjectLockEnabled = true)) { _, bucket ->
                    val lock = ObjectLockConfiguration(
                        objectLockEnabled = RuleStatus.Enabled,
                        rule = ObjectLockRule(DefaultRetention(RetentionMode.Governance, days = 1)),
                    )

                    bucket.settings.storage.objectLock
                        .shouldRoundTrip(lock)
                }
            }
        }

        context("settings RustFS refuses") {
            test("find no object lock on a bucket created without one") {
                withBucket { _, bucket ->
                    bucket.settings.storage.objectLock
                        .get()
                        .isNotFound() shouldBe true
                }
            }

            test("report ownership, analytics, metrics, inventory, tiering and metadata tables as not implemented") {
                withBucket { _, bucket ->
                    val settings = bucket.settings
                    val ownership = OwnershipControls(listOf(OwnershipRule(ObjectOwnership.BucketOwnerEnforced)))
                    val analytics = AnalyticsConfiguration(id = ID, storageClassAnalysis = StorageClassAnalysis())
                    val table = MetadataTableConfiguration(
                        TablesDestination(tableBucketArn = "arn:aws:s3tables:::bucket/b", tableName = "objects"),
                    )

                    settings.access.ownershipControls
                        .put(ownership)
                        .isUnsupported() shouldBe true
                    settings.access.ownershipControls
                        .get()
                        .isUnsupported() shouldBe true
                    settings.insights.analytics
                        .put(ID, analytics)
                        .isUnsupported() shouldBe true
                    settings.insights.metrics
                        .put(ID, MetricsConfiguration(id = ID))
                        .isUnsupported() shouldBe true
                    settings.insights.inventory
                        .get(ID)
                        .isUnsupported() shouldBe true
                    settings.storage.intelligentTiering
                        .get(ID)
                        .isUnsupported() shouldBe true
                    settings.insights.metadataTable
                        .create(table)
                        .isUnsupported() shouldBe true
                    settings.insights.metadataTable
                        .get()
                        .isUnsupported() shouldBe true
                }
            }

            test("report grants written as a document as not implemented and read the grant of the owner") {
                withBucket { _, bucket ->
                    val acl = bucket.settings.access.acl

                    acl.put(AccessControlPolicy()).isUnsupported() shouldBe true

                    val read = acl.get().value()
                    read.grants.map { grant -> grant.grantee } shouldBe listOf(granteeOf(read))
                }
            }

            test("refuse notifications and replication to targets RustFS was not given") {
                withBucket { _, bucket ->
                    val event = NotificationEvent.parse("s3:ObjectCreated:*")
                    val queue = QueueConfiguration(queue = QUEUE, events = listOf(event))
                    val notification = NotificationConfiguration(queueConfigurations = listOf(queue))
                    val replication = ReplicationConfiguration(role = ROLE)

                    bucket.settings.insights.notification
                        .put(notification)
                        .service()
                        .status shouldBe BAD_REQUEST
                    bucket.settings.storage.replication
                        .put(replication)
                        .service()
                        .status shouldBe BAD_REQUEST
                    bucket.settings.storage.replication
                        .get()
                        .isNotFound() shouldBe true
                }
            }
        }
    }
})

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

import com.davils.k3.client.fixture.S3Mock
import com.davils.k3.client.fixture.bucketName
import com.davils.k3.client.fixture.failsWith
import com.davils.k3.client.fixture.mockClient
import com.davils.k3.client.fixture.success
import com.davils.k3.client.fixture.successesOf
import com.davils.k3.client.fixture.xmlOf
import com.davils.k3.core.contract.accelerate.AccelerateConfiguration
import com.davils.k3.core.contract.access.AccessControlPolicy
import com.davils.k3.core.contract.access.OwnershipControls
import com.davils.k3.core.contract.access.PolicyStatus
import com.davils.k3.core.contract.access.PublicAccessBlock
import com.davils.k3.core.contract.analytics.AnalyticsConfiguration
import com.davils.k3.core.contract.analytics.AnalyticsListing
import com.davils.k3.core.contract.analytics.StorageClassAnalysis
import com.davils.k3.core.contract.cors.CorsConfiguration
import com.davils.k3.core.contract.encryption.EncryptionConfiguration
import com.davils.k3.core.contract.inventory.InventoryListing
import com.davils.k3.core.contract.lifecycle.LifecycleConfiguration
import com.davils.k3.core.contract.lock.ObjectLockConfiguration
import com.davils.k3.core.contract.logging.LoggingStatus
import com.davils.k3.core.contract.metadata.MetadataTable
import com.davils.k3.core.contract.metadata.MetadataTableConfiguration
import com.davils.k3.core.contract.metadata.MetadataTableDestination
import com.davils.k3.core.contract.metadata.TablesDestination
import com.davils.k3.core.contract.metadata.TablesDestinationResult
import com.davils.k3.core.contract.metrics.MetricsConfiguration
import com.davils.k3.core.contract.metrics.MetricsListing
import com.davils.k3.core.contract.notification.NotificationConfiguration
import com.davils.k3.core.contract.payment.RequestPaymentConfiguration
import com.davils.k3.core.contract.policy.BucketPolicy
import com.davils.k3.core.contract.policy.PolicyEffect
import com.davils.k3.core.contract.policy.PolicyJson
import com.davils.k3.core.contract.policy.PolicyPrincipal
import com.davils.k3.core.contract.policy.PolicyStatement
import com.davils.k3.core.contract.replication.ReplicationConfiguration
import com.davils.k3.core.contract.tagging.Tagging
import com.davils.k3.core.contract.tiering.TieringConfiguration
import com.davils.k3.core.contract.tiering.TieringListing
import com.davils.k3.core.contract.versioning.VersioningConfiguration
import com.davils.k3.core.contract.website.WebsiteConfiguration
import com.davils.k3.core.failure.Failure
import com.davils.k3.core.model.MetadataTableStatus
import com.davils.k3.core.model.Payer
import com.davils.k3.core.model.RuleStatus
import com.davils.kore.core.annotation.DavilsInternal
import com.davils.krypt.core.SecretText
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import io.kotest.matchers.string.shouldNotContain
import kotlinx.serialization.KSerializer

private const val CONTENT_MD5: String = "content-md5"
private const val NAME: String = "name"
private const val LONG_ID: Int = 65
private const val SERIAL: String = "arn:aws:iam::123456789012:mfa/root"

private suspend fun <T> exercise(
    mock: S3Mock,
    setting: Setting<T>,
    value: T,
    serializer: KSerializer<T>,
    resource: String,
) {
    mock.reply(body = xmlOf(serializer, value))
    setting.get().success()
    mock.last.method shouldBe "GET"
    mock.last.query shouldBe "$resource="
    mock.reply()
    setting.put(value).success()
    mock.last.method shouldBe "PUT"
    mock.last.query shouldBe "$resource="
    mock.last.header(CONTENT_MD5).shouldNotBeNull()
    if (setting is RemovableSetting<T>) {
        mock.reply(status = 204)
        setting.delete().success()
        mock.last.method shouldBe "DELETE"
    }
}

private val destination = TablesDestinationResult(
    tableBucketArn = NAME,
    tableName = NAME,
    tableArn = NAME,
    tableNamespace = NAME,
)

private val policy = BucketPolicy(
    statements = listOf(
        PolicyStatement(
            effect = PolicyEffect.Allow,
            principal = PolicyPrincipal.Everyone,
            actions = listOf("s3:GetObject"),
        ),
    ),
)

@OptIn(DavilsInternal::class)
class SettingsTest : FunSpec({
    test("reads, replaces and removes the settings of storage") {
        val mock = S3Mock()
        val storage = mockClient(mock).bucket(bucketName).settings.storage
        exercise(
            mock = mock,
            setting = storage.versioning,
            value = VersioningConfiguration(),
            serializer = VersioningConfiguration.serializer(),
            resource = "versioning",
        )
        exercise(
            mock = mock,
            setting = storage.lifecycle,
            value = LifecycleConfiguration(),
            serializer = LifecycleConfiguration.serializer(),
            resource = "lifecycle",
        )
        exercise(
            mock = mock,
            setting = storage.objectLock,
            value = ObjectLockConfiguration(),
            serializer = ObjectLockConfiguration.serializer(),
            resource = "object-lock",
        )
        exercise(
            mock = mock,
            setting = storage.replication,
            value = ReplicationConfiguration(role = NAME),
            serializer = ReplicationConfiguration.serializer(),
            resource = "replication",
        )
        exercise(
            mock = mock,
            setting = storage.encryption,
            value = EncryptionConfiguration(),
            serializer = EncryptionConfiguration.serializer(),
            resource = "encryption",
        )
        storage.toString() shouldBe "StorageSettings"
    }

    test("authenticates a change of versioning with a multi-factor device") {
        val mock = S3Mock()
        val storage = mockClient(mock).bucket(bucketName).settings.storage
        val versioning = storage.versioning
        mock.reply()
        versioning.put(VersioningConfiguration(), Mfa(SERIAL, SecretText.of("123456"))).success()
        mock.last.header("x-amz-mfa") shouldBe "$SERIAL 123456"
        versioning.toString() shouldContain "versioning"
    }

    test("reads, replaces and removes the settings of access") {
        val mock = S3Mock()
        val access = mockClient(mock).bucket(bucketName).settings.access
        exercise(
            mock = mock,
            setting = access.publicAccessBlock,
            value = PublicAccessBlock(),
            serializer = PublicAccessBlock.serializer(),
            resource = "publicAccessBlock",
        )
        exercise(
            mock = mock,
            setting = access.ownershipControls,
            value = OwnershipControls(),
            serializer = OwnershipControls.serializer(),
            resource = "ownershipControls",
        )
        exercise(
            mock = mock,
            setting = access.acl,
            value = AccessControlPolicy(),
            serializer = AccessControlPolicy.serializer(),
            resource = "acl",
        )
        mock.reply(body = xmlOf(PolicyStatus.serializer(), PolicyStatus(isPublic = true)))
        access.policyStatus
            .get()
            .success()
            .isPublic shouldBe true
        access.toString() shouldBe "AccessSettings"
    }

    test("keeps the bucket policy as JSON") {
        val mock = S3Mock()
        val access = mockClient(mock).bucket(bucketName).settings.access
        mock.reply(body = PolicyJson.encode(policy))
        access.policy.get().success() shouldBe policy
        mock.reply()
        access.policy.put(policy).success()
        mock.last.contentType shouldBe "application/json"
        mock.last.text shouldContain "s3:GetObject"
        mock.reply(body = "not json")
        access.policy.get().failsWith<Failure.Malformed>()
        access.policy.toString() shouldContain "policy"
    }

    test("reads, replaces and removes the settings of delivery") {
        val mock = S3Mock()
        val delivery = mockClient(mock).bucket(bucketName).settings.delivery
        exercise(
            mock = mock,
            setting = delivery.cors,
            value = CorsConfiguration(),
            serializer = CorsConfiguration.serializer(),
            resource = "cors",
        )
        exercise(
            mock = mock,
            setting = delivery.website,
            value = WebsiteConfiguration(),
            serializer = WebsiteConfiguration.serializer(),
            resource = "website",
        )
        exercise(
            mock = mock,
            setting = delivery.accelerate,
            value = AccelerateConfiguration(),
            serializer = AccelerateConfiguration.serializer(),
            resource = "accelerate",
        )
        exercise(
            mock = mock,
            setting = delivery.requestPayment,
            value = RequestPaymentConfiguration(payer = Payer.Requester),
            serializer = RequestPaymentConfiguration.serializer(),
            resource = "requestPayment",
        )
        delivery.toString() shouldBe "DeliverySettings"
    }

    test("reads and replaces the settings of insights and the tags of the bucket") {
        val mock = S3Mock()
        val settings = mockClient(mock).bucket(bucketName).settings
        exercise(
            mock = mock,
            setting = settings.insights.logging,
            value = LoggingStatus(),
            serializer = LoggingStatus.serializer(),
            resource = "logging",
        )
        exercise(
            mock = mock,
            setting = settings.insights.notification,
            value = NotificationConfiguration(),
            serializer = NotificationConfiguration.serializer(),
            resource = "notification",
        )
        exercise(
            mock = mock,
            setting = settings.tagging,
            value = Tagging(),
            serializer = Tagging.serializer(),
            resource = "tagging",
        )
        settings.insights.toString() shouldBe "InsightSettings"
        settings.toString() shouldBe "BucketSettings(photos)"
    }

    test("keeps catalogs of configurations by id and lists them page by page") {
        val mock = S3Mock()
        val insights = mockClient(mock).bucket(bucketName).settings.insights
        val analytics = AnalyticsConfiguration(id = "a1", storageClassAnalysis = StorageClassAnalysis())
        mock.reply(body = xmlOf(AnalyticsConfiguration.serializer(), analytics))
        insights.analytics.get("a1").success() shouldBe analytics
        mock.last.query shouldBe "analytics=&id=a1"
        mock.reply()
        insights.analytics.put("a1", analytics).success()
        mock.last.header(CONTENT_MD5).shouldNotBeNull()
        mock.reply(status = 204)
        insights.analytics.delete("a1").success()
        mock.reply(
            body = xmlOf(
                AnalyticsListing.serializer(),
                AnalyticsListing(listOf(analytics), nextContinuationToken = "next"),
            ),
        )
        mock.reply(body = xmlOf(AnalyticsListing.serializer(), AnalyticsListing(listOf(analytics))))
        successesOf(insights.analytics.list()) shouldBe listOf(analytics, analytics)
        mock.last.query shouldBe "analytics=&continuation-token=next"
        mock.reply(body = xmlOf(MetricsListing.serializer(), MetricsListing(listOf(MetricsConfiguration(id = "m")))))
        successesOf(insights.metrics.list()).single().id shouldBe "m"
        mock.reply(status = 204)
        insights.inventory.delete("i").success()
        mock.reply(body = xmlOf(InventoryListing.serializer(), InventoryListing(nextContinuationToken = "")))
        successesOf(insights.inventory.list()) shouldBe emptyList()
        insights.analytics.toString() shouldContain "analytics"
    }

    test("refuses an invalid id before anything is sent") {
        val mock = S3Mock()
        val storage = mockClient(mock).bucket(bucketName).settings.storage
        val tiering = storage.intelligentTiering
        tiering.get("").failsWith<Failure.Refused>()
        tiering.delete("a b").failsWith<Failure.Refused>()
        val configuration = TieringConfiguration(id = "t", status = RuleStatus.Enabled)
        tiering.put("x".repeat(LONG_ID), configuration).failsWith<Failure.Refused>()
        mock.requests.size shouldBe 0
        mock.reply(body = xmlOf(TieringListing.serializer(), TieringListing()))
        successesOf(tiering.list()) shouldBe emptyList()
    }

    test("reads, creates and removes the metadata table") {
        val mock = S3Mock()
        val insights = mockClient(mock).bucket(bucketName).settings.insights
        val table = insights.metadataTable
        val found = MetadataTable(
            configuration = MetadataTableDestination(destination),
            status = MetadataTableStatus.Failed,
        )
        mock.reply(body = xmlOf(MetadataTable.serializer(), found))
        table.get().success().status shouldBe MetadataTableStatus.Failed
        mock.last.query shouldBe "metadataTable="
        mock.reply()
        table.create(MetadataTableConfiguration(TablesDestination(NAME, NAME))).success()
        mock.last.method shouldBe "POST"
        mock.reply(status = 500)
        table.create(MetadataTableConfiguration(TablesDestination(NAME, NAME))).failsWith<Failure.Service>()
        mock.reply(status = 204)
        table.delete().success()
        table.toString() shouldContain "metadataTable"
    }

    test("checks and hides the code of a multi-factor device") {
        shouldThrow<IllegalArgumentException> { Mfa(" ", SecretText.of("1")) }
        shouldThrow<IllegalArgumentException> { Mfa("a b", SecretText.of("1")) }
        Mfa(SERIAL, SecretText.of("987654")).toString() shouldNotContain "987654"
    }
})

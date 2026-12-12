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

package com.davils.k3.client.objects

import com.davils.k3.client.fixture.S3Mock
import com.davils.k3.client.fixture.bucketName
import com.davils.k3.client.fixture.failsWith
import com.davils.k3.client.fixture.mockClient
import com.davils.k3.client.fixture.success
import com.davils.k3.client.fixture.xmlOf
import com.davils.k3.core.contract.access.AccessControlPolicy
import com.davils.k3.core.contract.attributes.ObjectAttributes
import com.davils.k3.core.contract.common.Tag
import com.davils.k3.core.contract.lock.LegalHold
import com.davils.k3.core.contract.lock.ObjectRetention
import com.davils.k3.core.contract.restore.RestoreRequest
import com.davils.k3.core.contract.tagging.Tagging
import com.davils.k3.core.encryption.Encryption
import com.davils.k3.core.failure.Failure
import com.davils.k3.core.model.ETag
import com.davils.k3.core.model.LegalHoldStatus
import com.davils.k3.core.model.ObjectKey
import com.davils.k3.core.model.VersionId
import com.davils.krypt.core.SecretBytes
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import io.kotest.matchers.string.shouldContain
import io.kotest.matchers.string.shouldNotContain
import kotlinx.io.bytestring.decodeToString

private const val CONTENT_MD5: String = "content-md5"
private const val VERSIONED: String = "tagging=&versionId=v1"
private const val KEY_SIZE: Int = 32
private const val ACCEPTED: Int = 202
private const val PARTS: Int = 5
private const val MARKER: Int = 2
private const val TOO_MANY_PARTS: Int = 1_001
private const val LONG_TOKEN: Int = 65

private val key = ObjectKey.parse("docs/report.csv")
private val source = ObjectKey.parse("docs/old.csv")
private val version = VersionId.parse("v1")

class FacetsTest : FunSpec({
    context("tagging") {
        test("reads, replaces and removes the tags of an object") {
            val mock = S3Mock()
            val bucket = mockClient(mock).bucket(bucketName)
            mock.reply(body = xmlOf(Tagging.serializer(), Tagging(listOf(Tag(key = "team", value = "ops")))))
            bucket.tagging.tags(key).success() shouldBe listOf(Tag(key = "team", value = "ops"))
            mock.last.query shouldBe "tagging="
            mock.reply()
            bucket.tagging.tag(key, listOf(Tag(key = "a", value = "b"))).success()
            mock.reply()
            bucket.tagging.tag(key, listOf(Tag(key = "a", value = "b")), version).success()
            mock.last.method shouldBe "PUT"
            mock.last.query shouldBe VERSIONED
            mock.last.header(CONTENT_MD5).shouldNotBeNull()
            mock.last.text shouldContain "<Key>a</Key>"
            mock.reply(status = 204)
            bucket.tagging.untag(key).success()
            mock.last.method shouldBe "DELETE"
            bucket.tagging.toString() shouldBe "ObjectTagging(photos)"
        }
    }

    context("locks") {
        test("reads and sets retention and legal holds") {
            val mock = S3Mock()
            val bucket = mockClient(mock).bucket(bucketName)
            mock.reply(body = xmlOf(ObjectRetention.serializer(), ObjectRetention()))
            bucket.locks.retention(key).success() shouldBe ObjectRetention()
            mock.last.query shouldBe "retention="
            mock.reply()
            bucket.locks.retain(key, ObjectRetention(), isGovernanceBypassed = true).success()
            mock.last.header("x-amz-bypass-governance-retention") shouldBe "true"
            mock.reply()
            bucket.locks.retain(key, ObjectRetention()).success()
            mock.last.header("x-amz-bypass-governance-retention").shouldBeNull()
            mock.reply(body = xmlOf(LegalHold.serializer(), LegalHold(LegalHoldStatus.On)))
            bucket.locks.legalHold(key).success() shouldBe LegalHoldStatus.On
            mock.last.query shouldBe "legal-hold="
            mock.reply()
            bucket.locks.hold(key, LegalHoldStatus.Off).success()
            mock.last.text shouldContain "OFF"
            bucket.locks.toString() shouldBe "ObjectLocks(photos)"
        }
    }

    context("access") {
        test("reads a policy and grants canned lists and whole policies") {
            val mock = S3Mock()
            val bucket = mockClient(mock).bucket(bucketName)
            mock.reply(body = xmlOf(AccessControlPolicy.serializer(), AccessControlPolicy()))
            bucket.access.policy(key).success() shouldBe AccessControlPolicy()
            mock.reply()
            bucket.access.grant(key, Access.Canned(CannedAcl.BucketOwnerFullControl)).success()
            mock.last.header("x-amz-acl") shouldBe "bucket-owner-full-control"
            mock.last.body.size shouldBe 0
            mock.reply()
            bucket.access.grant(key, Access.Policy(AccessControlPolicy()), version).success()
            mock.last.header(CONTENT_MD5).shouldNotBeNull()
            mock.last.query shouldBe "acl=&versionId=v1"
            bucket.access.toString() shouldBe "ObjectAccess(photos)"
        }

        test("knows the canned lists and compares access by value") {
            val named = listOf(
                CannedAcl.Private,
                CannedAcl.PublicRead,
                CannedAcl.PublicReadWrite,
                CannedAcl.AuthenticatedRead,
                CannedAcl.AwsExecRead,
                CannedAcl.BucketOwnerRead,
                CannedAcl.BucketOwnerFullControl,
            )
            named.map(CannedAcl::value).toSet().size shouldBe named.size
            CannedAcl.parseOrNull("log-delivery-write")?.value shouldBe "log-delivery-write"
            CannedAcl.parseOrNull("Private").shouldBeNull()
            CannedAcl.Private.toString() shouldBe "private"
            Access.Canned(CannedAcl.Private) shouldBe Access.Canned(CannedAcl.Private)
            Access.Canned(CannedAcl.Private).hashCode() shouldBe Access.Canned(CannedAcl.Private).hashCode()
            Access.Canned(CannedAcl.Private) shouldNotBe Access.Canned(CannedAcl.PublicRead)
            Access.Canned(CannedAcl.Private).equals(PARTS) shouldBe false
            Access.Canned(CannedAcl.Private).toString() shouldBe "Access.Canned(private)"
            Access.Policy(AccessControlPolicy()) shouldBe Access.Policy(AccessControlPolicy())
            Access.Policy(AccessControlPolicy()).hashCode() shouldBe AccessControlPolicy().hashCode()
            Access.Policy(AccessControlPolicy()) shouldNotBe Access.Canned(CannedAcl.Private)
            Access.Policy(AccessControlPolicy()).toString() shouldBe "Access.Policy"
        }
    }

    context("storage") {
        test("reads attributes with the parts and the customer key asked for") {
            val mock = S3Mock()
            val bucket = mockClient(mock).bucket(bucketName)
            mock.reply(body = xmlOf(ObjectAttributes.serializer(), ObjectAttributes()))
            val customer = Encryption.CustomerKey.ofOrNull(SecretBytes.copyOf(ByteArray(KEY_SIZE))).shouldNotBeNull()
            val options = AttributeOptions(
                versionId = version,
                maximumParts = PARTS,
                partNumberMarker = MARKER,
                customerKey = customer,
            )
            bucket.storage.attributes(key, options).success() shouldBe ObjectAttributes()
            mock.last.query shouldBe "attributes=&versionId=v1"
            mock.last.header("x-amz-object-attributes") shouldBe "ETag,Checksum,ObjectParts,StorageClass,ObjectSize"
            mock.last.header("x-amz-max-parts") shouldBe "5"
            mock.last.header("x-amz-part-number-marker") shouldBe "2"
            mock.last.header("x-amz-server-side-encryption-customer-algorithm") shouldBe "AES256"
        }

        test("reads all attributes by default") {
            val mock = S3Mock()
            val bucket = mockClient(mock).bucket(bucketName)
            mock.reply(body = xmlOf(ObjectAttributes.serializer(), ObjectAttributes()))
            bucket.storage.attributes(key).success() shouldBe ObjectAttributes()
            mock.last.header("x-amz-max-parts").shouldBeNull()
        }

        test("tells a started restoration from a restored object") {
            val mock = S3Mock()
            val bucket = mockClient(mock).bucket(bucketName)
            mock.reply(status = ACCEPTED)
            bucket.storage.restore(key, RestoreRequest()).success() shouldBe Restoration.Started
            mock.last.method shouldBe "POST"
            mock.last.query shouldBe "restore="
            mock.reply()
            bucket.storage.restore(key, RestoreRequest(), version).success() shouldBe Restoration.Restored
        }

        test("reads a torrent") {
            val mock = S3Mock()
            val bucket = mockClient(mock).bucket(bucketName)
            mock.reply(body = "d8:announce")
            val torrent = bucket.storage.torrent(key).success()
            torrent.decodeToString() shouldBe "d8:announce"
            mock.last.query shouldBe "torrent="
            bucket.storage.toString() shouldBe "ObjectStorage(photos)"
        }

        test("checks and describes attribute options") {
            shouldThrow<IllegalArgumentException> { AttributeOptions(maximumParts = 0) }
            shouldThrow<IllegalArgumentException> { AttributeOptions(maximumParts = TOO_MANY_PARTS) }
            shouldThrow<IllegalArgumentException> { AttributeOptions(partNumberMarker = -1) }
            AttributeOptions(maximumParts = PARTS) shouldBe AttributeOptions(maximumParts = PARTS)
            AttributeOptions(maximumParts = PARTS).hashCode() shouldBe AttributeOptions(maximumParts = PARTS).hashCode()
            AttributeOptions() shouldNotBe AttributeOptions(versionId = version)
            AttributeOptions().equals(PARTS) shouldBe false
            AttributeOptions(versionId = version).toString() shouldContain "versionId=v1"
        }
    }

    context("rename") {
        test("renames with conditions on both keys and a client token") {
            val mock = S3Mock()
            val bucket = mockClient(mock).bucket(bucketName)
            mock.reply()
            val options = RenameOptions(
                conditions = Conditions(ifNoneMatch = ETag.parse("*")),
                sourceConditions = Conditions(ifMatch = ETag.parse("abc")),
                clientToken = "token-1",
            )
            bucket.objects.rename(key, source, options).success()
            mock.last.method shouldBe "PUT"
            mock.last.query shouldBe "renameObject="
            mock.last.header("x-amz-rename-source") shouldBe "photos/docs/old.csv"
            mock.last.header("if-none-match").shouldNotBeNull()
            mock.last.header("x-amz-rename-source-if-match") shouldBe "\"abc\""
            mock.last.header("x-amz-client-token") shouldBe "token-1"
        }

        test("never retries a rename without a client token once it was sent") {
            val mock = S3Mock()
            val bucket = mockClient(mock).bucket(bucketName)
            mock.reply(status = 500)
            mock.reply()
            bucket.objects.rename(key, source).failsWith<Failure.Service>()
            mock.requests.size shouldBe 1
        }

        test("checks and describes rename options") {
            shouldThrow<IllegalArgumentException> { RenameOptions(clientToken = " ") }
            shouldThrow<IllegalArgumentException> { RenameOptions(clientToken = "t".repeat(LONG_TOKEN)) }
            RenameOptions(clientToken = "a") shouldBe RenameOptions(clientToken = "a")
            RenameOptions(clientToken = "a").hashCode() shouldBe RenameOptions(clientToken = "a").hashCode()
            RenameOptions() shouldNotBe RenameOptions(clientToken = "a")
            RenameOptions().equals(PARTS) shouldBe false
            RenameOptions(clientToken = "secret").toString() shouldNotContain "secret"
        }
    }
})

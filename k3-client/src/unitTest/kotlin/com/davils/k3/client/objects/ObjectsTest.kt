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

import com.davils.k3.client.fixture.Reply
import com.davils.k3.client.fixture.S3Mock
import com.davils.k3.client.fixture.bucketName
import com.davils.k3.client.fixture.failsWith
import com.davils.k3.client.fixture.mockClient
import com.davils.k3.client.fixture.soleOf
import com.davils.k3.client.fixture.success
import com.davils.k3.client.fixture.successesOf
import com.davils.k3.core.checksum.ChecksumAlgorithm
import com.davils.k3.core.checksum.checksum
import com.davils.k3.core.contract.common.Tag
import com.davils.k3.core.contract.delete.ObjectIdentifier
import com.davils.k3.core.encryption.Encryption
import com.davils.k3.core.failure.Failure
import com.davils.k3.core.model.ETag
import com.davils.k3.core.model.LegalHoldStatus
import com.davils.k3.core.model.Metadata
import com.davils.k3.core.model.ObjectKey
import com.davils.k3.core.model.PartNumber
import com.davils.k3.core.model.RetentionMode
import com.davils.k3.core.model.StorageClass
import com.davils.k3.core.model.VersionId
import com.davils.kapi.runtime.core.conditional.HttpDate
import com.davils.kapi.runtime.core.negotiation.MediaType
import com.davils.krypt.core.SecretBytes
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import kotlinx.coroutines.flow.asFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.fold
import kotlinx.coroutines.flow.toList
import kotlinx.io.bytestring.ByteString
import kotlinx.io.bytestring.decodeToString
import kotlinx.io.bytestring.encodeToByteString
import kotlin.time.Instant

private const val IF_MATCH: String = "if-match"
private const val HELLO: String = "hello world"
private const val VERSION_ID: String = "x-amz-version-id"
private const val CSV: String = "text/csv"
private const val QUOTED_E: String = "\"e\""
private const val OWNER: String = "x-amz-meta-owner"
private const val AES256_TEXT: String = "AES256"
private const val CONTENT_LENGTH: String = "content-length"
private const val CRC32C: String = "x-amz-checksum-crc32c"
private const val QUOTED_E1: String = "\"e1\""

private const val KEY_SIZE: Int = 32
private const val CSV_SIZE: Long = 11
private const val TAGS: Int = 3
private const val RANGED_SIZE: Long = 99
private const val LARGE: Long = 40_000
private const val SHORT_SIZE: Long = 5

private val key = ObjectKey.parse("docs/report.csv")
private val content = HELLO.encodeToByteString()
private val moment = Instant.parse("2026-11-14T10:00:00Z")
private val version = VersionId.parse("v1")

private fun crc(bytes: ByteString): String = ChecksumAlgorithm.Crc32c.checksum(bytes).value

private fun customerKey(): Encryption.CustomerKey {
    val secret = SecretBytes.copyOf(ByteArray(KEY_SIZE) { index -> index.toByte() })
    return Encryption.CustomerKey.ofOrNull(secret).shouldNotBeNull()
}

class ObjectsTest : FunSpec({
    context("put") {
        test("send the bytes with their checksum and every option as a header") {
            val mock = S3Mock()
            mock.reply(
                headers = mapOf(
                    "etag" to QUOTED_E1,
                    VERSION_ID to "v1",
                    CRC32C to crc(content),
                ),
            )
            val options = PutOptions(
                metadata = Metadata.of(mapOf("Owner" to "team")),
                tags = listOf(Tag(key = "a b", value = "c&d")),
                storageClass = StorageClass.StandardInfrequentAccess,
                encryption = Encryption.Kms.ofOrNull(keyId = "key").shouldNotBeNull(),
                cacheControl = "no-cache",
                contentDisposition = "attachment",
                contentEncoding = "gzip",
                contentLanguage = "de",
                lock = ObjectLock(
                    mode = RetentionMode.parse("GOVERNANCE"),
                    retainUntil = moment,
                    legalHold = LegalHoldStatus.parse("ON"),
                ),
            )
            mockClient(mock).use { client ->
                val objects = client.bucket(bucketName).objects
                val result = objects.put(key, Body.Bytes(content, MediaType.parse(CSV)), options).success()

                result.eTag shouldBe ETag.parse(QUOTED_E1)
                result.versionId shouldBe version
                result.checksum?.value shouldBe crc(content)
                val seen = mock.last
                seen.method shouldBe "PUT"
                seen.text shouldBe HELLO
                seen.contentType.orEmpty() shouldContain CSV
                seen.header(OWNER) shouldBe "team"
                seen.header("x-amz-tagging") shouldBe "a%20b=c%26d"
                seen.header("x-amz-storage-class") shouldBe "STANDARD_IA"
                seen.header("x-amz-server-side-encryption") shouldBe "aws:kms"
                seen.header("x-amz-object-lock-mode") shouldBe "GOVERNANCE"
                seen.header("x-amz-object-lock-legal-hold") shouldBe "ON"
                seen.header("cache-control") shouldBe "no-cache"
                seen.header("content-language") shouldBe "de"
                seen.header(CRC32C) shouldBe crc(content)
                seen.header("authorization").orEmpty() shouldContain OWNER
            }
        }

        test("write only if nothing exists or the entity tag matches") {
            val mock = S3Mock()
            mock.reply()
            mock.reply()
            mockClient(mock).use { client ->
                val objects = client.bucket(bucketName).objects
                objects.put(key, Body.Bytes(content), PutOptions(isCreateOnly = true)).success()
                mock.last.header("if-none-match") shouldBe "*"
                objects.put(key, Body.Bytes(content), PutOptions(ifMatch = ETag.parse(QUOTED_E))).success()
                mock.last.header(IF_MATCH) shouldBe QUOTED_E
            }
        }

        test("stream a body in signed chunks with a trailing checksum") {
            val mock = S3Mock()
            mock.reply()
            val pieces = List(3) { index -> ByteString(ByteArray(50_000) { (index + 1).toByte() }) }
            mockClient(mock).use { client ->
                val objects = client.bucket(bucketName).objects
                val body = Body.Stream(length = 150_000L) { pieces.asFlow() }
                objects.put(key, body).success()

                val seen = mock.last
                seen.header("content-encoding") shouldBe "aws-chunked"
                seen.header("x-amz-decoded-content-length") shouldBe "150000"
                seen.header("x-amz-trailer") shouldBe CRC32C
                seen.header("x-amz-content-sha256") shouldBe "STREAMING-AWS4-HMAC-SHA256-PAYLOAD-TRAILER"
                seen.text shouldContain "chunk-signature="
                seen.text shouldContain "x-amz-checksum-crc32c:"
                seen.text shouldContain "x-amz-trailer-signature:"
            }
        }

        test("refuse a stream that is not of its declared length and never retry it") {
            val mock = S3Mock()
            mock.fallback = { Reply(status = 200, body = "") }
            mockClient(mock).use { client ->
                val objects = client.bucket(bucketName).objects
                val short = Body.Stream(length = 10L) { flowOf(content.substring(startIndex = 0, endIndex = 5)) }
                val long = Body.Stream(length = 3L) { flowOf(content) }
                objects.put(key, short).failsWith<Failure.Refused>()
                objects.put(key, long).failsWith<Failure.Refused>()
            }
        }

        test("rethrow what the body of the caller throws") {
            val mock = S3Mock()
            mock.fallback = { Reply(status = 200, body = "") }
            mockClient(mock).use { client ->
                val objects = client.bucket(bucketName).objects
                val broken = Body.Stream(length = 10L) { flow { error("disk gone") } }
                shouldThrow<IllegalStateException> { objects.put(key, broken) }
            }
        }

        test("not retry a streamed body") {
            val mock = S3Mock()
            mockClient(mock).use { client ->
                val objects = client.bucket(bucketName).objects
                val body = Body.Stream(length = content.size.toLong()) { flowOf(content) }
                objects.put(key, body).failsWith<Failure.Service>()
                mock.requests shouldHaveSize 1
            }
        }
    }

    context("get") {
        test("read the object and its head and verify its checksum") {
            val mock = S3Mock()
            val headers = mapOf(
                "etag" to QUOTED_E1,
                "content-type" to CSV,
                CONTENT_LENGTH to "11",
                "last-modified" to HttpDate(moment.epochSeconds).toString(),
                OWNER to "team",
                VERSION_ID to "v1",
                "x-amz-storage-class" to "GLACIER",
                CRC32C to crc(content),
                "x-amz-mp-parts-count" to "2",
                "x-amz-tagging-count" to "3",
                "x-amz-object-lock-mode" to "COMPLIANCE",
                "x-amz-object-lock-retain-until-date" to "2026-12-01T00:00:00Z",
                "x-amz-object-lock-legal-hold" to "OFF",
            )
            mock.replyBytes(body = content.toByteArray(), headers = headers)
            mockClient(mock).use { client ->
                val objects = client.bucket(bucketName).objects
                val stored = objects.get(key, GetOptions(versionId = version)).success()

                stored.content shouldBe content
                val head = stored.head
                head.key shouldBe key
                head.size shouldBe CSV_SIZE
                head.eTag shouldBe ETag.parse(QUOTED_E1)
                head.lastModified shouldBe moment
                head.metadata["owner"] shouldBe "team"
                head.versionId shouldBe version
                head.storageClass shouldBe StorageClass.Glacier
                head.parts shouldBe 2
                head.tagCount shouldBe TAGS
                head.lock.shouldNotBeNull().retainUntil shouldBe Instant.parse("2026-12-01T00:00:00Z")
                head.mediaType.shouldNotBeNull().toString() shouldContain CSV
                mock.last.query shouldBe "versionId=v1"
                mock.last.header("x-amz-checksum-mode") shouldBe "ENABLED"
            }
        }

        test("fail when the checksum does not match") {
            val mock = S3Mock()
            mock.replyBytes(
                body = content.toByteArray(),
                headers = mapOf(CRC32C to crc("other".encodeToByteString())),
            )
            mockClient(mock, attempts = 1).use { client ->
                val objects = client.bucket(bucketName).objects
                objects.get(key).failsWith<Failure.ChecksumMismatch>()
            }
        }

        test("skip the check for ranges, parts and when asked") {
            val mock = S3Mock()
            val wrong = mapOf(CRC32C to crc("other".encodeToByteString()))
            mock.replyBytes(
                status = 206,
                body = content.toByteArray(),
                headers = wrong + ("content-range" to "bytes 0-10/99"),
            )
            mock.replyBytes(status = 206, body = content.toByteArray(), headers = wrong)
            mock.replyBytes(body = content.toByteArray(), headers = wrong)
            mockClient(mock).use { client ->
                val objects = client.bucket(bucketName).objects
                val ranged = objects.get(key, GetOptions(range = 0L..10L)).success()
                ranged.head.size shouldBe RANGED_SIZE
                mock.last.header("range") shouldBe "bytes=0-10"
                objects.get(key, GetOptions(partNumber = PartNumber.First)).success()
                mock.last.query shouldBe "partNumber=1"
                objects.get(key, GetOptions(isChecksumVerified = false)).success()
                mock.last.header("x-amz-checksum-mode") shouldBe null
            }
        }

        test("send conditions and the key of the customer") {
            val mock = S3Mock()
            mock.reply()
            val conditions = Conditions(
                ifMatch = ETag.parse("\"a\""),
                ifNoneMatch = ETag.parse("\"b\""),
                ifModifiedSince = moment,
                ifUnmodifiedSince = moment,
            )
            mockClient(mock).use { client ->
                val objects = client.bucket(bucketName).objects
                objects.get(key, GetOptions(conditions = conditions, customerKey = customerKey())).success()

                val seen = mock.last
                seen.header(IF_MATCH) shouldBe "\"a\""
                seen.header("if-none-match") shouldBe "\"b\""
                seen.header("if-modified-since") shouldBe HttpDate(moment.epochSeconds).toString()
                seen.header("x-amz-server-side-encryption-customer-algorithm") shouldBe AES256_TEXT
                seen.header("x-amz-server-side-encryption-customer-key").shouldNotBeNull()
                seen.header("x-amz-server-side-encryption-customer-key-md5").shouldNotBeNull()
            }
        }
    }

    context("read") {
        test("stream the content and verify it before the last byte") {
            val mock = S3Mock()
            val large = ByteString(ByteArray(LARGE.toInt()) { index -> index.toByte() })
            mock.replyBytes(
                body = large.toByteArray(),
                headers = mapOf(CRC32C to crc(large), CONTENT_LENGTH to "40000"),
            )
            mockClient(mock).use { client ->
                val objects = client.bucket(bucketName).objects
                val counted = objects.read(key) { head, chunks ->
                    head.size shouldBe LARGE
                    chunks.fold(0L) { sum, chunk -> sum + chunk.size }
                }
                val total = counted.success()

                total shouldBe LARGE
            }
        }

        test("end with a failure when the streamed checksum does not match") {
            val mock = S3Mock()
            mock.replyBytes(
                body = content.toByteArray(),
                headers = mapOf(CRC32C to crc("x".encodeToByteString())),
            )
            mockClient(mock).use { client ->
                val objects = client.bucket(bucketName).objects
                val outcome = objects.read(key) { _, chunks -> chunks.toList() }
                outcome.failsWith<Failure.ChecksumMismatch>()
                mock.requests shouldHaveSize 1
            }
        }

        test("report a refusal without calling the consumer") {
            val mock = S3Mock()
            mock.reply(status = 404, body = "<Error><Code>NoSuchKey</Code></Error>")
            mockClient(mock).use { client ->
                val objects = client.bucket(bucketName).objects
                val outcome = objects.read(key) { _, _ -> error("not called") }
                outcome.failsWith<Failure.Service>().isNotFound shouldBe true
            }
        }

        test("read an unverified stream") {
            val mock = S3Mock()
            mock.replyBytes(body = content.toByteArray())
            mockClient(mock).use { client ->
                val objects = client.bucket(bucketName).objects
                val read = objects.read(key, GetOptions(isChecksumVerified = false)) { _, chunks ->
                    chunks.toList().joinToString("") { chunk -> chunk.decodeToString() }
                }
                val text = read.success()
                text shouldBe HELLO
            }
        }
    }

    context("head") {
        test("read the head without content") {
            val mock = S3Mock()
            mock.reply(headers = mapOf(CONTENT_LENGTH to "5", "x-amz-meta-bad key" to "x"))
            mockClient(mock).use { client ->
                val objects = client.bucket(bucketName).objects
                val head = objects.head(key).success()
                head.size shouldBe SHORT_SIZE
                head.metadata shouldBe Metadata.None
                head.lock shouldBe null
                mock.last.method shouldBe "HEAD"
            }
        }
    }

    context("delete") {
        test("delete a version and report the marker") {
            val mock = S3Mock()
            mock.reply(status = 204, headers = mapOf("x-amz-delete-marker" to "true", VERSION_ID to "v1"))
            mockClient(mock).use { client ->
                val objects = client.bucket(bucketName).objects
                val options = DeleteOptions(
                    versionId = version,
                    ifMatch = ETag.parse(QUOTED_E),
                    isGovernanceBypassed = true,
                )
                val deletion = objects.delete(key, options).success()

                deletion.isDeleteMarker shouldBe true
                deletion.versionId shouldBe version
                mock.last.query shouldBe "versionId=v1"
                mock.last.header("x-amz-bypass-governance-retention") shouldBe "true"
                mock.last.header(IF_MATCH) shouldBe QUOTED_E
            }
        }

        test("delete many objects in one request") {
            val mock = S3Mock()
            mock.reply(
                body = "<DeleteResult><Deleted><Key>a</Key></Deleted><Error><Key>b</Key>" +
                    "<Code>AccessDenied</Code></Error></DeleteResult>",
            )
            mockClient(mock).use { client ->
                val objects = client.bucket(bucketName).objects
                val identifiers = listOf(ObjectIdentifier(ObjectKey.parse("a")), ObjectIdentifier(ObjectKey.parse("b")))
                val result = objects.deleteAll(identifiers, isQuiet = true).success()

                result.deleted shouldHaveSize 1
                result.errors shouldHaveSize 1
                mock.last.method shouldBe "POST"
                mock.last.query shouldBe "delete="
                mock.last.header("content-md5").shouldNotBeNull()
                mock.last.text shouldContain "<Quiet>true</Quiet>"
            }
        }

        test("refuse no objects or more than a thousand before sending") {
            val mock = S3Mock()
            mockClient(mock).use { client ->
                val objects = client.bucket(bucketName).objects
                val many = List(1_001) { index -> ObjectIdentifier(ObjectKey.parse("k$index")) }
                objects.deleteAll(emptyList()).failsWith<Failure.Refused>()
                objects.deleteAll(many).failsWith<Failure.Refused>()
                mock.requests shouldHaveSize 0
            }
        }
    }

    context("copy") {
        test("copy with replaced metadata, tags and a checksum") {
            val mock = S3Mock()
            mock.reply(
                body = "<CopyObjectResult><ETag>\"c\"</ETag>" +
                    "<LastModified>2026-11-14T10:00:00Z</LastModified></CopyObjectResult>",
            )
            val source = CopySource(
                bucket = bucketName,
                key = ObjectKey.parse("src dir/a.txt"),
                versionId = version,
                conditions = Conditions(ifMatch = ETag.parse("\"s\"")),
                customerKey = customerKey(),
            )
            val options = CopyOptions(
                metadata = Metadata.of(mapOf("k" to "v")),
                tags = listOf(Tag(key = "t", value = "u")),
                storageClass = StorageClass.Standard,
                encryption = Encryption.S3Managed,
                checksum = ChecksumAlgorithm.Sha256,
            )
            mockClient(mock).use { client ->
                val objects = client.bucket(bucketName).objects
                val copied = objects.copy(key, source, options).success()

                copied.eTag shouldBe ETag.parse("\"c\"")
                val seen = mock.last
                seen.header("x-amz-copy-source") shouldBe "/photos/src%20dir/a.txt?versionId=v1"
                seen.header("x-amz-copy-source-if-match") shouldBe "\"s\""
                seen.header("x-amz-copy-source-server-side-encryption-customer-algorithm") shouldBe AES256_TEXT
                seen.header("x-amz-metadata-directive") shouldBe "REPLACE"
                seen.header("x-amz-tagging-directive") shouldBe "REPLACE"
                seen.header("x-amz-checksum-algorithm") shouldBe "SHA256"
                seen.header("x-amz-server-side-encryption") shouldBe AES256_TEXT
            }
        }
    }

    context("list") {
        test("list every page and decode the keys") {
            val mock = S3Mock()
            mock.reply(
                body =
                "<ListBucketResult><Name>photos</Name><IsTruncated>true</IsTruncated><EncodingType>url</EncodingType>" +
                    "<NextContinuationToken>t1</NextContinuationToken>" +
                    "<Contents><Key>a%20b</Key><LastModified>2026-11-14T10:00:00Z</LastModified>" +
                    "<Size>1</Size></Contents>" +
                    "<CommonPrefixes><Prefix>dir%2F</Prefix></CommonPrefixes></ListBucketResult>",
            )
            mock.reply(
                body = "<ListBucketResult><Name>photos</Name><IsTruncated>false</IsTruncated>" +
                    "<Contents><Key>c</Key><LastModified>2026-11-14T10:00:00Z</LastModified><Size>2</Size>" +
                    "</Contents></ListBucketResult>",
            )
            mockClient(mock).use { client ->
                val options = ListOptions(prefix = "a", delimiter = "/", startAfter = "0", pageSize = 2)
                val objects = client.bucket(bucketName).objects
                val entries = successesOf(objects.list(options))

                entries.filterIsInstance<ListEntry.Object>().map { entry -> entry.summary.key.value } shouldBe listOf(
                    "a b",
                    "c",
                )
                entries.filterIsInstance<ListEntry.Prefix>().map { entry -> entry.prefix } shouldBe listOf("dir/")
                mock.requests[0].query shouldContain "list-type=2"
                mock.requests[0].query shouldContain "max-keys=2"
                mock.requests[0].query shouldContain "start-after=0"
                mock.requests[1].query shouldContain "continuation-token=t1"
            }
        }

        test("end with the failure of a page") {
            val mock = S3Mock()
            mock.reply(status = 403, body = "<Error><Code>AccessDenied</Code></Error>")
            mockClient(mock).use { client ->
                val objects = client.bucket(bucketName).objects
                val outcomes = objects.list().toList()
                outcomes shouldHaveSize 1
                outcomes.single().failsWith<Failure.Service>()
            }
        }

        test("fail on a key that cannot be decoded") {
            val mock = S3Mock()
            mock.reply(
                body = "<ListBucketResult><Name>photos</Name><EncodingType>url</EncodingType>" +
                    "<Contents><Key>%zz</Key><LastModified>2026-11-14T10:00:00Z</LastModified><Size>1</Size>" +
                    "</Contents></ListBucketResult>",
            )
            mockClient(mock).use { client ->
                val objects = client.bucket(bucketName).objects
                soleOf(objects.list()).failsWith<Failure.Malformed>()
            }
        }

        test("list versions, delete markers and prefixes") {
            val mock = S3Mock()
            mock.reply(
                body =
                "<ListVersionsResult><Name>photos</Name><IsTruncated>true</IsTruncated>" +
                    "<EncodingType>url</EncodingType>" +
                    "<NextKeyMarker>k%201</NextKeyMarker><NextVersionIdMarker>v9</NextVersionIdMarker>" +
                    "<Version><Key>k%201</Key><VersionId>v1</VersionId><IsLatest>true</IsLatest>" +
                    "<LastModified>2026-11-14T10:00:00Z</LastModified><Size>1</Size></Version>" +
                    "<DeleteMarker><Key>k2</Key><VersionId>v2</VersionId><IsLatest>false</IsLatest>" +
                    "<LastModified>2026-11-14T10:00:00Z</LastModified></DeleteMarker>" +
                    "<CommonPrefixes><Prefix>p%2F</Prefix></CommonPrefixes></ListVersionsResult>",
            )
            mock.reply(
                body = "<ListVersionsResult><Name>photos</Name><IsTruncated>false</IsTruncated></ListVersionsResult>",
            )
            mockClient(mock).use { client ->
                val objects = client.bucket(bucketName).objects
                val entries = successesOf(objects.versions())

                val version = entries.filterIsInstance<VersionEntry.Version>().single()
                version.version.key.value shouldBe "k 1"
                entries.filterIsInstance<VersionEntry.DeleteMarker>() shouldHaveSize 1
                entries.filterIsInstance<VersionEntry.Prefix>().single().prefix shouldBe "p/"
                mock.requests[0].query shouldContain "versions="
                mock.requests[1].query shouldContain "key-marker=k%201"
                mock.requests[1].query shouldContain "version-id-marker=v9"
            }
        }
    }

    context("options") {
        test("refuse what cannot be read or listed") {
            shouldThrow<IllegalArgumentException> { GetOptions(range = -1L..3L) }
            shouldThrow<IllegalArgumentException> { GetOptions(range = 5L..3L) }
            shouldThrow<IllegalArgumentException> { GetOptions(range = 0L..1L, partNumber = PartNumber.First) }
            shouldThrow<IllegalArgumentException> { ListOptions(pageSize = 0) }
            shouldThrow<IllegalArgumentException> { ListOptions(pageSize = 1_001) }
            shouldThrow<IllegalArgumentException> { Body.Stream(length = -1L) { flowOf() } }
        }

        test("are values with a description") {
            PutOptions() shouldBe PutOptions()
            GetOptions().hashCode() shouldBe GetOptions().hashCode()
            Conditions.None.toString() shouldContain "Conditions"
            ListOptions(prefix = "a").toString() shouldContain "ListOptions"
        }
    }
})

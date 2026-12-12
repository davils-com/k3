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

package com.davils.k3.client.internal.engine

import com.davils.k3.client.fixture.Reply
import com.davils.k3.client.fixture.S3Mock
import com.davils.k3.client.fixture.bucketName
import com.davils.k3.client.fixture.failsWith
import com.davils.k3.client.fixture.mockClient
import com.davils.k3.client.fixture.soleOf
import com.davils.k3.client.fixture.success
import com.davils.k3.client.objects.Body
import com.davils.k3.client.objects.CopySource
import com.davils.k3.client.objects.ObjectLock
import com.davils.k3.client.objects.PutOptions
import com.davils.k3.client.uploads.UploadOptions
import com.davils.k3.core.Limits
import com.davils.k3.core.checksum.ChecksumAlgorithm
import com.davils.k3.core.encryption.Encryption
import com.davils.k3.core.failure.Failure
import com.davils.k3.core.model.Metadata
import com.davils.k3.core.model.ObjectKey
import com.davils.k3.core.model.PartNumber
import com.davils.k3.core.model.RetentionMode
import com.davils.k3.core.model.UploadId
import com.davils.krypt.core.SecretBytes
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.flow.toList
import kotlinx.io.bytestring.encodeToByteString

private const val VERSIONS: String = "ListVersionsResult"
private const val OBJECTS: String = "ListBucketResult"

private const val KEY_SIZE: Int = 32
private const val PAGES: Int = 6
private const val MALFORMED_VERSIONS: Int = 3

private const val MOMENT: String = "<LastModified>2026-11-14T10:00:00Z</LastModified>"
private const val URL: String = "<EncodingType>url</EncodingType>"
private val TOO_LONG: String = "e".repeat(Limits.MAX_IDENTIFIER_LENGTH + 1)
private val key = ObjectKey.parse("k")
private val body = Body.Bytes("x".encodeToByteString())

private fun customer(): Encryption.CustomerKey =
    Encryption.CustomerKey.ofOrNull(SecretBytes.copyOf(ByteArray(KEY_SIZE) { 1 })).shouldNotBeNull()

private fun listing(name: String, inner: String): String =
    "<$name><Name>photos</Name><Bucket>photos</Bucket>$inner</$name>"

class EngineEdgesTest : FunSpec({
    context("headers") {
        test("describe every kind of encryption") {
            val mock = S3Mock()
            mock.fallback = { Reply(status = 200, body = "") }
            val kms = Encryption.Kms.ofOrNull(keyId = "k1", context = mapOf("a" to "b"), isBucketKeyEnabled = true)
            val dual = Encryption.DualLayerKms.ofOrNull(keyId = "k2", context = mapOf("c" to "d"))
            mockClient(mock).use { client ->
                val objects = client.bucket(bucketName).objects
                objects.put(key, body, PutOptions(encryption = kms.shouldNotBeNull())).success()
                mock.last.header("x-amz-server-side-encryption-aws-kms-key-id") shouldBe "k1"
                mock.last.header("x-amz-server-side-encryption-context").shouldNotBeNull()
                mock.last.header("x-amz-server-side-encryption-bucket-key-enabled") shouldBe "true"
                objects.put(key, body, PutOptions(encryption = dual.shouldNotBeNull())).success()
                mock.last.header("x-amz-server-side-encryption") shouldBe "aws:kms:dsse"
                val plain = PutOptions(encryption = Encryption.DualLayerKms.ofOrNull().shouldNotBeNull())
                objects.put(key, body, plain).success()
                mock.last.header("x-amz-server-side-encryption-context") shouldBe null
                objects.put(key, body, PutOptions(encryption = customer())).success()
                mock.last.header("x-amz-server-side-encryption-customer-algorithm") shouldBe "AES256"
                val governed = PutOptions(lock = ObjectLock(mode = RetentionMode.parse("GOVERNANCE")))
                objects.put(key, body, governed).success()
                mock.last.header("x-amz-object-lock-retain-until-date") shouldBe null
            }
        }

        test("leave out what has no value") {
            Headers.optional("a" to null, "b" to "c") shouldBe mapOf("b" to "c")
            Headers.tagging(emptyList()) shouldBe emptyMap()
            Headers.metadata(Metadata.of(mapOf("a" to "b"))).keys shouldBe setOf("x-amz-meta-a")
        }
    }

    context("answers") {
        test("leave out what cannot be read in a head") {
            val mock = S3Mock()
            val garbage = mapOf(
                "etag" to TOO_LONG,
                "last-modified" to "yesterday",
                "content-range" to "bytes */x",
                "x-amz-storage-class" to TOO_LONG,
                "x-amz-version-id" to TOO_LONG,
                "x-amz-object-lock-mode" to TOO_LONG,
                "x-amz-object-lock-retain-until-date" to "soon",
                "x-amz-object-lock-legal-hold" to TOO_LONG,
                "x-amz-checksum-crc32c" to "!",
            )
            mock.reply(headers = garbage)
            mock.reply(headers = mapOf("x-amz-object-lock-legal-hold" to "ON"))
            mockClient(mock).use { client ->
                val objects = client.bucket(bucketName).objects
                val head = objects.head(key).success()
                head.eTag shouldBe null
                head.lastModified shouldBe null
                head.size shouldBe 0
                head.storageClass shouldBe null
                head.versionId shouldBe null
                head.lock shouldBe null
                head.checksums shouldBe emptyList()
                val locked = objects.head(key).success()
                locked.lock.shouldNotBeNull()
            }
        }

        test("leave out what cannot be read after a write") {
            val mock = S3Mock()
            mock.reply(headers = mapOf("etag" to TOO_LONG, "x-amz-checksum-sha256" to "AAAA"))
            mock.reply(headers = mapOf("etag" to TOO_LONG))
            mockClient(mock).use { client ->
                val objects = client.bucket(bucketName).objects
                val uploads = client.bucket(bucketName).uploads
                val result = objects.put(key, body).success()
                result.eTag shouldBe null
                result.checksum shouldBe null
                val upload = uploads.resume(key, UploadId.parse("u"))
                upload.uploadPart(PartNumber.First, body).failsWith<Failure.Malformed>()
            }
        }
    }

    context("listings") {
        test("stop at a page that is not truncated or names no next marker") {
            val mock = S3Mock()
            mock.reply(
                body = listing(
                    name = OBJECTS,
                    inner =
                    "<IsTruncated>false</IsTruncated><NextContinuationToken>t</NextContinuationToken>",
                ),
            )
            mock.reply(
                body = listing(
                    name = OBJECTS,
                    inner =
                    "<IsTruncated>true</IsTruncated><NextContinuationToken></NextContinuationToken>",
                ),
            )
            mock.reply(body = listing(name = VERSIONS, inner = "<IsTruncated>true</IsTruncated>"))
            mock.reply(body = listing(name = "ListMultipartUploadsResult", inner = "<IsTruncated>true</IsTruncated>"))
            mock.reply(
                body = "<ListAllMyBucketsResult><Buckets></Buckets><ContinuationToken></ContinuationToken>" +
                    "</ListAllMyBucketsResult>",
            )
            mock.reply(
                body = "<ListPartsResult><Bucket>photos</Bucket><Key>k</Key><UploadId>u</UploadId>" +
                    "<IsTruncated>false</IsTruncated><NextPartNumberMarker>3</NextPartNumberMarker></ListPartsResult>",
            )
            mockClient(mock).use { client ->
                val buckets = client.buckets
                val bucket = client.bucket(bucketName)
                bucket.objects.list().toList() shouldBe emptyList()
                bucket.objects.list().toList() shouldBe emptyList()
                bucket.objects.versions().toList() shouldBe emptyList()
                bucket.uploads.list().toList() shouldBe emptyList()
                buckets.list().toList() shouldBe emptyList()
                val resumed = bucket.uploads.resume(key, UploadId.parse("u"))
                resumed.parts().toList() shouldBe emptyList()
                mock.requests.size shouldBe PAGES
            }
        }

        test("fail on keys that cannot be decoded in versions, markers, prefixes and uploads") {
            val version = "<VersionId>v</VersionId><IsLatest>true</IsLatest>$MOMENT"
            val pages = listOf(
                listing(name = VERSIONS, inner = "$URL<Version><Key>%zz</Key>$version</Version>"),
                listing(name = VERSIONS, inner = "$URL<DeleteMarker><Key>%zz</Key>$version</DeleteMarker>"),
                listing(
                    name = VERSIONS,
                    inner = "$URL<CommonPrefixes><Prefix>%zz</Prefix></CommonPrefixes>",
                ),
                listing(name = OBJECTS, inner = "$URL<CommonPrefixes><Prefix>%zz</Prefix></CommonPrefixes>"),
                listing(
                    name = "ListMultipartUploadsResult",
                    inner =
                    "$URL<Upload><Key>%zz</Key><UploadId>u</UploadId>" +
                        "<Initiated>2026-11-14T10:00:00Z</Initiated></Upload>",
                ),
            )
            val mock = S3Mock()
            pages.forEach { page -> mock.reply(body = page) }
            mockClient(mock).use { client ->
                val bucket = client.bucket(bucketName)
                repeat(MALFORMED_VERSIONS) {
                    soleOf(bucket.objects.versions()).failsWith<Failure.Malformed>()
                }
                soleOf(bucket.objects.list()).failsWith<Failure.Malformed>()
                soleOf(bucket.uploads.list()).failsWith<Failure.Malformed>()
            }
        }
    }

    context("multipart uploads") {
        test("name the checksum of a part only for the algorithm of the upload") {
            val mock = S3Mock()
            mock.reply(
                body = "<InitiateMultipartUploadResult><Bucket>photos</Bucket><Key>k</Key><UploadId>u</UploadId>" +
                    "</InitiateMultipartUploadResult>",
            )
            mock.reply(headers = mapOf("etag" to "\"p\"", "x-amz-checksum-crc32" to "AAAAAA=="))
            mock.reply(body = "<CopyPartResult><ETag>\"c\"</ETag></CopyPartResult>")
            mockClient(mock).use { client ->
                val uploads = client.bucket(bucketName).uploads
                val options = UploadOptions(encryption = customer(), checksum = ChecksumAlgorithm.Sha256)
                val upload = uploads.start(key, options).success()
                mock.last.header("x-amz-server-side-encryption-customer-algorithm") shouldBe "AES256"
                upload.uploadPart(PartNumber.First, body).success().checksum shouldBe null
                mock.last.header("x-amz-server-side-encryption-customer-key-md5").shouldNotBeNull()
                upload.copyPart(PartNumber.of(2), CopySource(bucketName, key)).success().checksum shouldBe null
            }
        }
    }
})

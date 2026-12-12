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

package com.davils.k3.client.uploads

import com.davils.k3.client.fixture.Reply
import com.davils.k3.client.fixture.S3Mock
import com.davils.k3.client.fixture.bucketName
import com.davils.k3.client.fixture.failsWith
import com.davils.k3.client.fixture.mockClient
import com.davils.k3.client.fixture.success
import com.davils.k3.client.objects.Body
import com.davils.k3.client.objects.CopySource
import com.davils.k3.core.checksum.ChecksumAlgorithm
import com.davils.k3.core.checksum.checksum
import com.davils.k3.core.failure.Failure
import com.davils.k3.core.model.ETag
import com.davils.k3.core.model.Metadata
import com.davils.k3.core.model.ObjectKey
import com.davils.k3.core.model.PartNumber
import com.davils.k3.core.model.UploadId
import com.davils.kapi.runtime.core.negotiation.MediaType
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import kotlinx.coroutines.flow.toList
import kotlinx.io.bytestring.encodeToByteString

private const val QUOTED_A: String = "\"a\""

private val key = ObjectKey.parse("big.bin")
private val uploadId = UploadId.parse("u-1")
private val part = "part".encodeToByteString()
private val second = PartNumber.of(2)

class UploadsTest : FunSpec({
    context("start") {
        test("start an upload with its checksum and options, and never retry it after it was sent") {
            val mock = S3Mock()
            mock.reply(
                body = "<InitiateMultipartUploadResult><Bucket>photos</Bucket><Key>big.bin</Key>" +
                    "<UploadId>u-1</UploadId></InitiateMultipartUploadResult>",
            )
            mock.reply(status = 500)
            mockClient(mock).use { client ->
                val uploads = client.bucket(bucketName).uploads
                val upload = uploads.start(key, UploadOptions(metadata = Metadata.of(mapOf("a" to "b")))).success()

                upload.uploadId shouldBe uploadId
                upload.checksum shouldBe ChecksumAlgorithm.Crc32c
                mock.last.method shouldBe "POST"
                mock.last.query shouldBe "uploads="
                mock.last.header("x-amz-checksum-algorithm") shouldBe "CRC32C"
                mock.last.header("x-amz-meta-a") shouldBe "b"
                uploads.start(key).failsWith<Failure.Service>()
                mock.requests shouldHaveSize 2
            }
        }

        test("name the media type of the object it starts") {
            val mock = S3Mock()
            mock.reply(
                body = "<InitiateMultipartUploadResult><Bucket>photos</Bucket><Key>big.bin</Key>" +
                    "<UploadId>u-1</UploadId></InitiateMultipartUploadResult>",
            )
            mockClient(mock).use { client ->
                val options = UploadOptions(mediaType = MediaType.parse("image/png"))

                val uploads = client.bucket(bucketName).uploads
                uploads.start(key, options).success()

                mock.last.contentType shouldBe "image/png"
            }
        }
    }

    context("parts") {
        test("upload a part with its checksum and name it on completion") {
            val mock = S3Mock()
            val crc = ChecksumAlgorithm.Crc32c.checksum(part).value
            mock.reply(headers = mapOf("etag" to "\"p1\"", "x-amz-checksum-crc32c" to crc))
            mock.reply(headers = mapOf("etag" to "\"p2\""))
            mock.reply(
                body = "<CompleteMultipartUploadResult><Bucket>photos</Bucket><Key>big.bin</Key>" +
                    "<ETag>\"all\"</ETag></CompleteMultipartUploadResult>",
            )
            mockClient(mock).use { client ->
                val uploads = client.bucket(bucketName).uploads
                val upload = uploads.resume(key, uploadId)
                val first = upload.uploadPart(PartNumber.First, Body.Bytes(part)).success()
                mock.last.query shouldBe "partNumber=1&uploadId=u-1"
                mock.last.header("x-amz-checksum-crc32c") shouldBe crc
                first.checksum.shouldNotBeNull().value shouldBe crc
                val next = upload.uploadPart(second, Body.Bytes(part)).success()
                next.checksum shouldBe null

                val completed = upload.complete(listOf(next, first)).success()
                completed.eTag shouldBe ETag.parse("\"all\"")
                val document = mock.last.text
                document.indexOf("<PartNumber>1</PartNumber>") shouldBe document.indexOf("<PartNumber>")
                document shouldContain "<ChecksumCRC32C>$crc</ChecksumCRC32C>"
            }
        }

        test("fail a part without an entity tag") {
            val mock = S3Mock()
            mock.reply()
            mockClient(mock).use { client ->
                val uploads = client.bucket(bucketName).uploads
                val upload = uploads.resume(key, uploadId)
                upload.uploadPart(PartNumber.First, Body.Bytes(part)).failsWith<Failure.Malformed>()
            }
        }

        test("copy a range into a part") {
            val mock = S3Mock()
            mock.reply(
                body = "<CopyPartResult><ETag>\"c1\"</ETag><ChecksumCRC32C>AAAAAA==</ChecksumCRC32C></CopyPartResult>",
            )
            mock.reply(body = "<CopyPartResult></CopyPartResult>")
            mockClient(mock).use { client ->
                val uploads = client.bucket(bucketName).uploads
                val upload = uploads.resume(key, uploadId)
                val source = CopySource(bucketName, ObjectKey.parse("src"))
                val copied = upload.copyPart(PartNumber.First, source, range = 0L..99L).success()

                copied.eTag shouldBe ETag.parse("\"c1\"")
                copied.checksum.shouldNotBeNull().value shouldBe "AAAAAA=="
                mock.last.header("x-amz-copy-source-range") shouldBe "bytes=0-99"
                upload.copyPart(second, source).failsWith<Failure.Malformed>()
            }
        }

        test("copy a part checked with every other algorithm") {
            ChecksumAlgorithm.entries.forEach { algorithm ->
                val mock = S3Mock()
                val element = "Checksum" + algorithm.wireName
                val value = algorithm.checksum(part).value
                mock.reply(body = "<CopyPartResult><ETag>\"c\"</ETag><$element>$value</$element></CopyPartResult>")
                mockClient(mock).use { client ->
                    val uploads = client.bucket(bucketName).uploads
                    val upload = uploads.resume(key, uploadId, checksum = algorithm)
                    val copied = upload.copyPart(PartNumber.First, CopySource(bucketName, key)).success()
                    copied.checksum.shouldNotBeNull().algorithm shouldBe algorithm
                }
            }
        }

        test("list the parts page by page") {
            val mock = S3Mock()
            mock.reply(
                body = "<ListPartsResult><Bucket>photos</Bucket><Key>big.bin</Key><UploadId>u-1</UploadId>" +
                    "<IsTruncated>true</IsTruncated><NextPartNumberMarker>1</NextPartNumberMarker>" +
                    "<Part><PartNumber>1</PartNumber><ETag>\"p1\"</ETag><Size>4</Size></Part></ListPartsResult>",
            )
            mock.reply(
                body = "<ListPartsResult><Bucket>photos</Bucket><Key>big.bin</Key><UploadId>u-1</UploadId>" +
                    "<Part><PartNumber>2</PartNumber><ETag>\"p2\"</ETag><Size>4</Size></Part></ListPartsResult>",
            )
            mockClient(mock).use { client ->
                val uploads = client.bucket(bucketName).uploads
                val resumed = uploads.resume(key, uploadId)
                val parts = resumed.parts().toList()

                parts.map { outcome -> outcome.success().partNumber } shouldBe listOf(1, 2)
                mock.last.query shouldContain "part-number-marker=1"
            }
        }
    }

    context("completion") {
        test("refuse no parts or a number named twice before sending") {
            val mock = S3Mock()
            mockClient(mock).use { client ->
                val uploads = client.bucket(bucketName).uploads
                val upload = uploads.resume(key, uploadId)
                val one = UploadedPart(PartNumber.First, ETag.parse(QUOTED_A))
                upload.complete(emptyList()).failsWith<Failure.Refused>()
                upload.complete(listOf(one, one)).failsWith<Failure.Refused>()
                mock.requests shouldHaveSize 0
            }
        }

        test("fail on an error inside an answer with status 200 and abort") {
            val mock = S3Mock()
            mock.fallback = {
                Reply(
                    status = 200,
                    body = "<Error><Code>InvalidPart</Code></Error>",
                )
            }
            mockClient(mock).use { client ->
                val uploads = client.bucket(bucketName).uploads
                val upload = uploads.resume(key, uploadId)
                val one = UploadedPart(PartNumber.First, ETag.parse(QUOTED_A))
                upload.complete(listOf(one)).failsWith<Failure.Service>()
                mock.requests shouldHaveSize 1
            }
            val aborting = S3Mock()
            aborting.reply(status = 204)
            mockClient(aborting).use { client ->
                val uploads = client.bucket(bucketName).uploads
                val resumed = uploads.resume(key, uploadId)
                resumed.abort().success()
                aborting.last.method shouldBe "DELETE"
                aborting.last.query shouldBe "uploadId=u-1"
            }
        }
    }

    context("list") {
        test("list the uploads in progress and decode their keys") {
            val mock = S3Mock()
            mock.reply(
                body = "<ListMultipartUploadsResult><Bucket>photos</Bucket><IsTruncated>true</IsTruncated>" +
                    "<EncodingType>url</EncodingType><NextKeyMarker>a%20b</NextKeyMarker>" +
                    "<NextUploadIdMarker>u-1</NextUploadIdMarker>" +
                    "<Upload><Key>a%20b</Key><UploadId>u-1</UploadId>" +
                    "<Initiated>2026-11-14T10:00:00Z</Initiated></Upload>" +
                    "</ListMultipartUploadsResult>",
            )
            mock.reply(body = "<ListMultipartUploadsResult><Bucket>photos</Bucket></ListMultipartUploadsResult>")
            mockClient(mock).use { client ->
                val bucket = client.bucket(bucketName)
                val uploads = bucket.uploads.list(prefix = "a").toList()

                val upload = uploads.single().success()
                upload.key.value shouldBe "a b"
                mock.requests[0].query shouldContain "prefix=a"
                mock.requests[1].query shouldContain "key-marker=a%20b"
                mock.requests[1].query shouldContain "upload-id-marker=u-1"
            }
        }
    }

    test("describe themselves and compare by value") {
        val mock = S3Mock()
        mockClient(mock).use { client ->
            val uploads = client.bucket(bucketName).uploads
            uploads.toString() shouldBe "Uploads(photos)"
            uploads.resume(key, uploadId).toString() shouldContain "u-1"
        }
        UploadOptions() shouldBe UploadOptions()
        UploadOptions().hashCode() shouldBe UploadOptions().hashCode()
        UploadOptions().toString() shouldContain "Crc32c"
        val one = UploadedPart(PartNumber.First, ETag.parse(QUOTED_A))
        one shouldBe UploadedPart(PartNumber.First, ETag.parse(QUOTED_A))
        one.hashCode() shouldBe UploadedPart(PartNumber.First, ETag.parse(QUOTED_A)).hashCode()
        one.toString() shouldContain "number=1"
    }
})

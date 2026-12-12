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

import com.davils.k3.client.fixture.S3Mock
import com.davils.k3.client.fixture.bucketName
import com.davils.k3.client.fixture.failsWith
import com.davils.k3.client.fixture.mockClient
import com.davils.k3.client.fixture.soleOf
import com.davils.k3.client.fixture.success
import com.davils.k3.client.objects.Body
import com.davils.k3.client.objects.ListEntry
import com.davils.k3.client.objects.ListOptions
import com.davils.k3.client.objects.ObjectLock
import com.davils.k3.client.objects.PutOptions
import com.davils.k3.core.checksum.ChecksumAlgorithm
import com.davils.k3.core.checksum.checksum
import com.davils.k3.core.contract.delete.ObjectIdentifier
import com.davils.k3.core.failure.ErrorCode
import com.davils.k3.core.failure.Failure
import com.davils.k3.core.model.ObjectKey
import com.davils.k3.core.model.Region
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldNotContain
import io.kotest.matchers.types.shouldBeInstanceOf
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.toList
import kotlinx.io.bytestring.encodeToByteString
import kotlin.time.Instant

private const val RETAIN_UNTIL: String = "2027-01-01T00:00:00Z"

private const val PAGES: Int = 4

private val key = ObjectKey.parse("k")
private val content = "x".encodeToByteString()
private const val MOMENT: String = "<LastModified>2026-11-14T10:00:00Z</LastModified>"

class MoreEdgesTest : FunSpec({
    context("writes") {
        test("join aws-chunked with the content encoding of the caller") {
            val mock = S3Mock()
            mock.reply()
            mockClient(mock).use { client ->
                val objects = client.bucket(bucketName).objects
                val body = Body.Stream(length = 1) { flowOf(content) }
                objects.put(key, body, PutOptions(contentEncoding = "gzip")).success()
                mock.last.header("content-encoding") shouldBe "aws-chunked,gzip"
            }
        }

        test("report only the checksum of the chosen algorithm and delete loudly by default") {
            val mock = S3Mock()
            val sha1 = ChecksumAlgorithm.Sha1.checksum(content).value
            mock.reply(headers = mapOf("x-amz-checksum-sha1" to sha1))
            mock.reply(body = "<DeleteResult></DeleteResult>")
            mockClient(mock).use { client ->
                val objects = client.bucket(bucketName).objects
                objects.put(key, Body.Bytes(content)).success().checksum shouldBe null
                objects.deleteAll(listOf(ObjectIdentifier(key))).success()
                mock.last.text shouldNotContain "<Quiet>"
            }
        }

        test("send a lock with only a date or a hold") {
            val mock = S3Mock()
            mock.reply()
            mockClient(mock).use { client ->
                val objects = client.bucket(bucketName).objects
                val lock = ObjectLock(retainUntil = Instant.parse(RETAIN_UNTIL))
                objects.put(key, Body.Bytes(content), PutOptions(lock = lock)).success()
                mock.last.header("x-amz-object-lock-mode") shouldBe null
                mock.last.header("x-amz-object-lock-retain-until-date") shouldBe RETAIN_UNTIL
            }
        }
    }

    context("reads") {
        test("read a lock that names only its date") {
            val mock = S3Mock()
            mock.reply(headers = mapOf("x-amz-object-lock-retain-until-date" to RETAIN_UNTIL))
            mockClient(mock).use { client ->
                val objects = client.bucket(bucketName).objects
                val head = objects.head(key).success()
                head.lock.shouldNotBeNull().mode shouldBe null
            }
        }
    }

    context("errors") {
        test("prefer the region of the header and fall back to the status for an unknown code") {
            val mock = S3Mock()
            mock.reply(
                status = 403,
                body = "<Error><Code></Code><Region>eu-west-1</Region></Error>",
                headers = mapOf("x-amz-bucket-region" to "eu-central-1"),
            )
            mock.reply(status = 403, body = "<Error><Region>not a region</Region></Error>")
            mock.reply(status = 403, body = "<Other/>")
            mockClient(mock, attempts = 1).use { client ->
                val buckets = client.buckets
                val first = buckets.exists(bucketName).failsWith<Failure.Service>()
                first.code shouldBe ErrorCode.AccessDenied
                first.region shouldBe Region.EuCentral1
                buckets.exists(bucketName).failsWith<Failure.Service>().region shouldBe null
                buckets.exists(bucketName).failsWith<Failure.Service>().code shouldBe
                    ErrorCode.AccessDenied
            }
        }
    }

    context("listings") {
        test("go on without a version marker and stop when a page is not truncated") {
            val mock = S3Mock()
            mock.reply(
                body = "<ListVersionsResult><Name>photos</Name><IsTruncated>true</IsTruncated>" +
                    "<NextKeyMarker>a</NextKeyMarker></ListVersionsResult>",
            )
            mock.reply(
                body = "<ListVersionsResult><Name>photos</Name><IsTruncated>false</IsTruncated>" +
                    "<NextKeyMarker>b</NextKeyMarker></ListVersionsResult>",
            )
            mock.reply(
                body = "<ListMultipartUploadsResult><Bucket>photos</Bucket><IsTruncated>true</IsTruncated>" +
                    "<NextKeyMarker>a</NextKeyMarker></ListMultipartUploadsResult>",
            )
            mock.reply(
                body = "<ListMultipartUploadsResult><Bucket>photos</Bucket><IsTruncated>false</IsTruncated>" +
                    "<NextKeyMarker>b</NextKeyMarker></ListMultipartUploadsResult>",
            )
            mockClient(mock).use { client ->
                val bucket = client.bucket(bucketName)
                bucket.objects.versions().toList() shouldBe emptyList()
                mock.last.query shouldBe "max-keys=1000&encoding-type=url&versions=&key-marker=a"
                bucket.uploads.list().toList() shouldBe emptyList()
                mock.last.query shouldBe "uploads=&encoding-type=url&key-marker=a"
                mock.requests.size shouldBe PAGES
            }
        }

        test("refuse an empty delimiter") {
            shouldThrow<IllegalArgumentException> { ListOptions(delimiter = "") }
            ListOptions(delimiter = "/").delimiter shouldBe "/"
        }

        test("list summaries with a plain encoding") {
            val mock = S3Mock()
            mock.reply(
                body = "<ListBucketResult><Name>photos</Name><Contents><Key>a%20b</Key>$MOMENT<Size>1</Size>" +
                    "</Contents></ListBucketResult>",
            )
            mockClient(mock).use { client ->
                val objects = client.bucket(bucketName).objects
                val entry = soleOf(objects.list()).success()
                val listed = entry.shouldBeInstanceOf<ListEntry.Object>()
                listed.summary.key.value shouldBe
                    "a%20b"
            }
        }
    }
})

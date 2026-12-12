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

package com.davils.k3.client.bucket

import com.davils.k3.client.Client
import com.davils.k3.client.fixture.S3Mock
import com.davils.k3.client.fixture.failsWith
import com.davils.k3.client.fixture.mockClient
import com.davils.k3.client.fixture.success
import com.davils.k3.client.fixture.successesOf
import com.davils.k3.client.fixture.tlsContext
import com.davils.k3.client.fixture.xmlOf
import com.davils.k3.core.contract.bucket.BucketSummary
import com.davils.k3.core.contract.bucket.DirectoryBucketListing
import com.davils.k3.core.contract.session.SessionCredentials
import com.davils.k3.core.contract.session.SessionResult
import com.davils.k3.core.endpoint.Endpoint
import com.davils.k3.core.failure.Failure
import com.davils.k3.core.model.BucketName
import com.davils.k3.core.model.ObjectKey
import com.davils.k3.core.model.Region
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import io.kotest.matchers.string.shouldNotContain
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

private const val SESSION_HEADER: String = "x-amz-s3session-token"
private const val SESSION_VALUE: String = "session-token"
private const val SESSION_KEY: String = "session-secret"
private const val SESSION_QUERY: String = "session="
private const val CALLS: Int = 3

private val directory = BucketName.parse("logs--euc1-az1--x-s3")
private val key = ObjectKey.parse("a.txt")
private val far = Instant.parse("2099-01-01T00:00:00Z")

private fun sessionXml(expiration: Instant = far): String = xmlOf(
    SessionResult.serializer(),
    SessionResult(
        SessionCredentials(
            sessionToken = SESSION_VALUE,
            secretAccessKey = SESSION_KEY,
            accessKeyId = "ASIASESSION",
            expiration = expiration,
        ),
    ),
)

private suspend fun awsClient(mock: S3Mock): Client {
    val context = tlsContext()
    return mockClient(mock) {
        endpoint = Endpoint.aws(Region.EuCentral1)
        region = Region.EuCentral1
        isPlainHttpAllowed = false
        tls = context
    }
}

class DirectoryBucketsTest : FunSpec({
    test("lists directory buckets through the control endpoint, page by page") {
        val mock = S3Mock()
        val summary = BucketSummary(name = directory, creationDate = far)
        mock.reply(body = xmlOf(DirectoryBucketListing.serializer(), DirectoryBucketListing(listOf(summary), "next")))
        mock.reply(body = xmlOf(DirectoryBucketListing.serializer(), DirectoryBucketListing(listOf(summary), "")))
        val client = awsClient(mock)
        successesOf(client.directoryBuckets.list()).map(BucketSummary::name) shouldBe listOf(directory, directory)
        mock.requests.first().host shouldBe "s3express-control.eu-central-1.amazonaws.com"
        mock.last.query shouldBe "continuation-token=next"
        mock.last.header("authorization") shouldContain "/s3express/aws4_request"
        client.directoryBuckets.toString() shouldBe "DirectoryBuckets"
    }

    test("creates a session of a directory bucket on request") {
        val mock = S3Mock()
        mock.reply(body = sessionXml())
        val buckets = awsClient(mock).directoryBuckets
        val session = buckets.session(directory, SessionMode.ReadOnly).success()
        session.accessKeyId shouldBe "ASIASESSION"
        session.expiration shouldBe far
        session.toString() shouldNotContain SESSION_KEY
        mock.last.host shouldBe "logs--euc1-az1--x-s3.s3express-euc1-az1.eu-central-1.amazonaws.com"
        mock.last.query shouldBe SESSION_QUERY
        mock.last.header("x-amz-create-session-mode") shouldBe "ReadOnly"
    }

    test("refuses a session of a bucket that is no directory bucket") {
        val mock = S3Mock()
        val buckets = awsClient(mock).directoryBuckets
        buckets.session(BucketName.parse("photos")).failsWith<Failure.Refused>()
        mock.requests.size shouldBe 0
    }

    test("signs the calls to a directory bucket with one cached session") {
        val mock = S3Mock()
        mock.reply(body = sessionXml())
        mock.reply(status = 204)
        mock.reply(status = 204)
        val bucket = awsClient(mock).bucket(directory)
        bucket.objects.delete(key).success()
        bucket.objects.delete(key).success()
        mock.requests.size shouldBe CALLS
        val creation = mock.requests.first()
        creation.query shouldBe SESSION_QUERY
        creation.header(SESSION_HEADER).shouldBeNull()
        val calls = mock.requests.drop(1)
        calls.map { seen -> seen.header(SESSION_HEADER) } shouldBe listOf(SESSION_VALUE, SESSION_VALUE)
    }

    test("creates a new session once the old one is about to expire") {
        val mock = S3Mock()
        mock.reply(body = sessionXml(Instant.parse("2000-01-01T00:00:00Z")))
        mock.reply(status = 204)
        mock.reply(body = sessionXml())
        mock.reply(status = 204)
        val bucket = awsClient(mock).bucket(directory)
        bucket.objects.delete(key).success()
        bucket.objects.delete(key).success()
        mock.requests.map { seen -> seen.query } shouldBe listOf(SESSION_QUERY, "", SESSION_QUERY, "")
    }

    test("fails a call to a directory bucket whose session cannot be created") {
        val mock = S3Mock()
        mock.reply(status = 403)
        val bucket = awsClient(mock).bucket(directory)
        bucket.objects.delete(key).failsWith<Failure.Service>()
    }

    test("fails to presign when the session cannot be created") {
        val mock = S3Mock()
        mock.reply(status = 403)
        val presigner = awsClient(mock).bucket(directory).presigner
        presigner.get(key, expiresIn = 5.minutes).failsWith<Failure.Service>()
    }

    test("presigns with the session of a directory bucket") {
        val mock = S3Mock()
        mock.reply(body = sessionXml())
        val presigner = awsClient(mock).bucket(directory).presigner
        val presigned = presigner.get(key, expiresIn = 5.minutes).success()
        presigned.url shouldContain "s3express-euc1-az1"
        presigned.url shouldContain "X-Amz-S3session-Token"
    }
})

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

package com.davils.k3.client.presign

import com.davils.k3.auth.credentials.CredentialsProvider
import com.davils.k3.client.fixture.S3Mock
import com.davils.k3.client.fixture.bucketName
import com.davils.k3.client.fixture.failsWith
import com.davils.k3.client.fixture.failure
import com.davils.k3.client.fixture.mockClient
import com.davils.k3.client.fixture.success
import com.davils.k3.core.failure.Failure
import com.davils.k3.core.model.ObjectKey
import com.davils.k3.core.model.PartNumber
import com.davils.k3.core.model.UploadId
import com.davils.k3.core.model.VersionId
import com.davils.kore.core.outcome.Outcome
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import io.kotest.matchers.string.shouldStartWith
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

private val key = ObjectKey.parse("a b.txt")

class PresignerTest : FunSpec({
    context("presigning") {
        test("sign every kind of request without sending anything") {
            val mock = S3Mock()
            mockClient(mock).use { client ->
                val presigner = client.bucket(bucketName).presigner
                val get = presigner.get(key, 5.minutes, VersionId.parse("v1")).success()
                val head = presigner.head(key, 1.seconds).success()
                val put = presigner.put(key, 7.days).success()
                val delete = presigner.delete(key, 5.minutes).success()
                val presignedPart = presigner.uploadPart(
                    key = key,
                    uploadId = UploadId.parse("u-1"),
                    number = PartNumber.First,
                    expiresIn = 5.minutes,
                )
                val part = presignedPart.success()

                get.url shouldStartWith "http://localhost:9000/photos/a%20b.txt?"
                get.url shouldContain "versionId=v1"
                get.url shouldContain "X-Amz-Expires=300"
                get.url shouldContain "X-Amz-Signature="
                head.method.wireName shouldBe "HEAD"
                put.url shouldContain "X-Amz-Expires=604800"
                delete.method.wireName shouldBe "DELETE"
                part.url shouldContain "partNumber=1"
                part.url shouldContain "uploadId=u-1"
                mock.requests shouldHaveSize 0
                presigner.toString() shouldBe "Presigner(photos)"
            }
        }

        test("refuse a validity outside one second to seven days") {
            val mock = S3Mock()
            mockClient(mock).use { client ->
                val presigner = client.bucket(bucketName).presigner
                presigner.get(key, 0.seconds).failsWith<Failure.Refused>()
                presigner.get(key, 7.days + 1.seconds).failsWith<Failure.Refused>()
            }
        }

        test("fail without credentials and once the client is closed") {
            val mock = S3Mock()
            val failing = CredentialsProvider { Outcome.Failure(Failure.Credentials("none")) }
            mockClient(mock) { credentials = failing }.use { client ->
                val presigner = client.bucket(bucketName).presigner
                presigner.get(key, 1.minutes).failure() shouldBe Failure.Credentials("none")
            }
            val client = mockClient(mock)
            client.close()
            val presigner = client.bucket(bucketName).presigner
            presigner.get(key, 1.minutes).failure() shouldBe Failure.Closed
        }
    }
})

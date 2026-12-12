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

import com.davils.k3.client.fixture.S3Mock
import com.davils.k3.client.fixture.bucketName
import com.davils.k3.client.fixture.failsWith
import com.davils.k3.client.fixture.mockClient
import com.davils.k3.client.fixture.success
import com.davils.k3.client.fixture.successesOf
import com.davils.k3.core.failure.Failure
import com.davils.k3.core.model.ObjectOwnership
import com.davils.k3.core.model.Region
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain

private const val NAMESPACE: String = " xmlns=\"http://s3.amazonaws.com/doc/2006-03-01/\""

class BucketsTest : FunSpec({
    context("create") {
        test("send no location in us-east-1 and the region elsewhere") {
            val mock = S3Mock()
            mock.reply()
            mock.reply()
            mockClient(mock).use { client ->
                val buckets = client.buckets
                buckets.create(bucketName).success()
                mock.last.method shouldBe "PUT"
                mock.last.path shouldBe "/photos"
                mock.last.body.size shouldBe 0

                val creation = BucketCreation(
                    region = Region.EuCentral1,
                    isObjectLockEnabled = true,
                    ownership = ObjectOwnership.BucketOwnerEnforced,
                )
                buckets.create(bucketName, creation).success()
                mock.last.text shouldContain "<LocationConstraint>eu-central-1</LocationConstraint>"
                mock.last.header("x-amz-bucket-object-lock-enabled") shouldBe "true"
                mock.last.header("x-amz-object-ownership") shouldBe "BucketOwnerEnforced"
            }
        }
    }

    context("delete") {
        test("delete the bucket") {
            val mock = S3Mock()
            mock.reply(status = 204)
            mockClient(mock).use { client ->
                val buckets = client.buckets
                buckets.delete(bucketName).success()
                mock.last.method shouldBe "DELETE"
            }
        }
    }

    context("exists") {
        test("answer whether the bucket exists and fail on anything else") {
            val mock = S3Mock()
            mock.reply()
            mock.reply(status = 404)
            mock.reply(status = 403)
            mockClient(mock).use { client ->
                val buckets = client.buckets
                buckets.exists(bucketName).success() shouldBe true
                buckets.exists(bucketName).success() shouldBe false
                buckets.exists(bucketName).failsWith<Failure.Service>()
            }
        }
    }

    context("region") {
        test("read the location and map the legacy names") {
            val mock = S3Mock()
            mock.reply(body = "<LocationConstraint$NAMESPACE>eu-central-1</LocationConstraint>")
            mock.reply(body = "<LocationConstraint$NAMESPACE>EU</LocationConstraint>")
            mock.reply(body = "<LocationConstraint$NAMESPACE/>")
            mock.reply(body = "<LocationConstraint>no region!</LocationConstraint>")
            mockClient(mock).use { client ->
                val buckets = client.buckets
                buckets.region(bucketName).success() shouldBe Region.EuCentral1
                buckets.region(bucketName).success() shouldBe Region.EuWest1
                buckets.region(bucketName).success() shouldBe Region.UsEast1
                buckets.region(bucketName).failsWith<Failure.Malformed>()
                mock.last.query shouldBe "location="
            }
        }
    }

    context("list") {
        test("list every page of buckets") {
            val mock = S3Mock()
            mock.reply(
                body = "<ListAllMyBucketsResult$NAMESPACE><Buckets><Bucket><Name>a-bucket</Name>" +
                    "<CreationDate>2026-11-14T10:00:00Z</CreationDate></Bucket></Buckets>" +
                    "<ContinuationToken>t1</ContinuationToken></ListAllMyBucketsResult>",
            )
            mock.reply(
                body = "<ListAllMyBucketsResult><Buckets><Bucket><Name>b-bucket</Name>" +
                    "<CreationDate>2026-11-14T10:00:00Z</CreationDate></Bucket></Buckets></ListAllMyBucketsResult>",
            )
            mockClient(mock).use { client ->
                val buckets = client.buckets
                val listed = successesOf(buckets.list(prefix = "a"))
                val names = listed.map { bucket -> bucket.name.value }

                names shouldBe listOf("a-bucket", "b-bucket")
                mock.requests shouldHaveSize 2
                mock.requests[0].path shouldBe "/"
                mock.requests[0].query shouldBe "max-buckets=1000&prefix=a"
                mock.requests[1].query shouldContain "continuation-token=t1"
            }
        }
    }

    test("describe themselves") {
        val mock = S3Mock()
        mockClient(mock).use { client ->
            val buckets = client.buckets
            buckets.toString() shouldBe "Buckets(s3)"
            client.bucket(bucketName).toString() shouldContain "photos"
            BucketCreation() shouldBe BucketCreation()
            BucketCreation().hashCode() shouldBe BucketCreation().hashCode()
            BucketCreation(region = Region.EuWest1).toString() shouldContain "eu-west-1"
        }
    }
})

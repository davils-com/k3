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

import com.davils.k3.client.fixture.isUnsupported
import com.davils.k3.client.fixture.withClient
import com.davils.k3.client.objects.Body
import com.davils.k3.core.model.BucketName
import com.davils.k3.core.model.ObjectKey
import com.davils.k3.fixture.server.Docker
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.flow.toList
import kotlinx.io.bytestring.encodeToByteString

private val DIRECTORY: BucketName = BucketName.parse("k3-photos--usw2-az1--x-s3")

class DirectoryBucketsIntegrationTest : FunSpec({
    context("S3 Express, which RustFS does not offer").config(enabledIf = { Docker.isAvailable }) {
        test("refuse to list directory buckets") {
            withClient { client ->
                val pages = client.directoryBuckets.list().toList()

                pages shouldHaveSize 1
                pages.single().isUnsupported() shouldBe true
            }
        }

        test("refuse to create a session and so every call that needs one") {
            withClient { client ->
                val photo = Body.Bytes("photo".encodeToByteString())

                val session = client.directoryBuckets.session(DIRECTORY)
                val put = client.bucket(DIRECTORY).objects.put(ObjectKey.parse("photo"), photo)

                session.isUnsupported() shouldBe true
                put.isUnsupported() shouldBe true
            }
        }
    }
})

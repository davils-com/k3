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

import com.davils.k3.client.fixture.contentOf
import com.davils.k3.client.fixture.service
import com.davils.k3.client.fixture.value
import com.davils.k3.client.fixture.values
import com.davils.k3.client.fixture.withBucket
import com.davils.k3.client.objects.Body
import com.davils.k3.client.objects.CopySource
import com.davils.k3.core.contract.multipart.UploadSummary
import com.davils.k3.core.failure.ErrorCode
import com.davils.k3.core.model.ETag
import com.davils.k3.core.model.ObjectKey
import com.davils.k3.core.model.PartNumber
import com.davils.k3.fixture.server.Docker
import com.davils.kore.core.outcome.Outcome
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldContain
import io.kotest.matchers.collections.shouldNotContain
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.toList
import kotlinx.io.bytestring.ByteString
import kotlinx.io.bytestring.encodeToByteString

private const val MINIMUM_PART: Int = 5 * 1024 * 1024
private const val PATTERN: Int = 251

private val KEY: ObjectKey = ObjectKey.parse("images/router.bin")
private val FIRST: PartNumber = PartNumber.of(1)
private val SECOND: PartNumber = PartNumber.of(2)
private val TAIL: ByteString = "the end".encodeToByteString()

private fun large(): ByteString = ByteString(ByteArray(MINIMUM_PART) { index -> (index % PATTERN).toByte() })

private fun streamed(bytes: ByteString): Body.Stream = Body.Stream(length = bytes.size.toLong()) { flowOf(bytes) }

private fun joined(first: ByteString, second: ByteString): ByteString =
    ByteString(first.toByteArray() + second.toByteArray())

private fun ids(summaries: List<UploadSummary>): List<String> = summaries.map { summary -> summary.uploadId.value }

class UploadsIntegrationTest : FunSpec({
    context("multipart uploads on RustFS").config(enabledIf = { Docker.isAvailable }) {
        test("assemble an object from a part of bytes and a streamed part of a resumed upload") {
            withBucket { _, bucket ->
                val head = large()
                val upload = bucket.uploads.start(KEY).value()
                val resumed = bucket.uploads.resume(KEY, upload.uploadId)

                val first = resumed.uploadPart(FIRST, Body.Bytes(head)).value()
                val second = upload.uploadPart(SECOND, streamed(TAIL)).value()
                val listed = upload.parts().values()
                val running = ids(bucket.uploads.list().values())
                val completed = upload.complete(listOf(second, first)).value()

                listed.map { part -> part.partNumber } shouldBe listOf(1, 2)
                running shouldContain upload.uploadId.value
                completed.eTag.shouldNotBeNull()
                bucket.contentOf(KEY) shouldBe joined(first = head, second = TAIL)
            }
        }

        test("copy a part from a range of another object") {
            withBucket { _, bucket ->
                val source = ObjectKey.parse("images/source.bin")
                val content = joined(first = large(), second = TAIL)
                bucket.objects.put(source, Body.Bytes(content)).value()
                val upload = bucket.uploads.start(KEY).value()
                val range = 0L until MINIMUM_PART.toLong()

                val copied = upload.copyPart(FIRST, CopySource(bucket.name, source), range).value()
                val tail = upload.uploadPart(SECOND, Body.Bytes(TAIL)).value()
                upload.complete(listOf(copied, tail)).value()

                bucket.contentOf(KEY) shouldBe content
            }
        }

        test("abort an upload and forget it") {
            withBucket { _, bucket ->
                val upload = bucket.uploads.start(KEY).value()

                upload.abort().value()
                val running = ids(bucket.uploads.list().values())
                val parts = upload.parts().toList()
                val completed = upload.complete(listOf(UploadedPart(FIRST, ETag.parse("\"x\""))))

                running shouldNotContain upload.uploadId.value
                parts.none { part -> part is Outcome.Success } shouldBe true
                completed.service().code shouldBe ErrorCode.NoSuchUpload
            }
        }
    }
})

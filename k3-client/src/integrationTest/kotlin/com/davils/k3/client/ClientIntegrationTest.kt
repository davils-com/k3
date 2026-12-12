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
package com.davils.k3.client

import com.davils.k3.client.bucket.Bucket
import com.davils.k3.client.objects.Body
import com.davils.k3.client.objects.CopyOptions
import com.davils.k3.client.objects.CopySource
import com.davils.k3.client.objects.GetOptions
import com.davils.k3.client.objects.ListEntry
import com.davils.k3.client.objects.ListOptions
import com.davils.k3.client.objects.PutOptions
import com.davils.k3.client.objects.VersionEntry
import com.davils.k3.client.uploads.UploadedPart
import com.davils.k3.core.checksum.ChecksumAlgorithm
import com.davils.k3.core.checksum.checksum
import com.davils.k3.core.contract.common.Tag
import com.davils.k3.core.contract.delete.ObjectIdentifier
import com.davils.k3.core.contract.versioning.VersioningConfiguration
import com.davils.k3.core.failure.ErrorCode
import com.davils.k3.core.failure.Failure
import com.davils.k3.core.model.BucketName
import com.davils.k3.core.model.Metadata
import com.davils.k3.core.model.ObjectKey
import com.davils.k3.core.model.PartNumber
import com.davils.k3.core.model.VersioningStatus
import com.davils.k3.fixture.client.TestClients
import com.davils.k3.fixture.server.Docker
import com.davils.k3.fixture.server.Servers
import com.davils.kapi.runtime.core.negotiation.MediaType
import com.davils.kore.core.outcome.Outcome
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldContain
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.fold
import kotlinx.coroutines.flow.toList
import kotlinx.io.bytestring.ByteString
import kotlinx.io.bytestring.encodeToByteString
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import kotlin.time.Duration.Companion.minutes

private const val LARGE: Int = 9 * 1024 * 1024
private const val PIECE: Int = 64 * 1024
private const val PATTERN: Int = 251
private const val UNITS_END: Long = 4
private const val HTTP_OK: Int = 200
private const val OWNER: String = "owner"
private const val NETWORK: String = "network"

private val KEY: ObjectKey = ObjectKey.parse("racks/rack 1.yaml")
private val CONTENT: ByteString = "units: 42".encodeToByteString()
private val YAML: MediaType = MediaType.parse("text/yaml")
private const val PART: Int = 5 * 1024 * 1024

private fun large(): ByteString = ByteString(ByteArray(LARGE) { index -> (index % PATTERN).toByte() })

private fun piecesOf(bytes: ByteString): Flow<ByteString> = flow {
    var offset = 0
    while (offset < bytes.size) {
        val end = minOf(a = offset + PIECE, b = bytes.size)
        emit(bytes.substring(startIndex = offset, endIndex = end))
        offset = end
    }
}

private fun <T> Outcome<T, Failure>.value(): T = shouldBeInstanceOf<Outcome.Success<T>>().value

private fun Outcome<*, Failure>.service(): Failure.Service {
    val failure = shouldBeInstanceOf<Outcome.Failure<Failure>>()
    return failure.failure.shouldBeInstanceOf<Failure.Service>()
}

private suspend fun <T> Flow<Outcome<T, Failure>>.values(): List<T> = toList().map { outcome -> outcome.value() }

private suspend fun Bucket.contentOf(key: ObjectKey): ByteString {
    val stored = objects.get(key).value()
    return stored.content
}

private suspend fun Bucket.keys(): List<String> {
    val entries = objects.list().values()
    return entries.filterIsInstance<ListEntry.Object>().map { entry -> entry.summary.key.value }
}

private suspend fun withBucket(test: suspend (Client, Bucket) -> Unit) {
    TestClients.plain(Servers.plain).use { client ->
        val name = TestClients.bucket()
        client.buckets.create(name).value()
        test(client, client.bucket(name))
    }
}

class ClientIntegrationTest : FunSpec({
    context("RustFS").config(enabledIf = { Docker.isAvailable }) {
        context("buckets") {
            test("create a bucket, find it, list it and delete it") {
                TestClients.plain(Servers.plain).use { client ->
                    val name = TestClients.bucket()

                    client.buckets.create(name).value()

                    client.buckets.exists(name).value() shouldBe true
                    val names = client.buckets.list().values()
                    names.map { summary -> summary.name } shouldContain name
                    client.buckets.delete(name).value()
                    client.buckets.exists(name).value() shouldBe false
                }
            }

            test("report a bucket that does not exist") {
                TestClients.plain(Servers.plain).use { client ->
                    val missing = client.bucket(BucketName.parse("k3-missing")).objects

                    missing.get(KEY).service().code shouldBe ErrorCode.NoSuchBucket
                }
            }
        }

        context("writing and reading") {
            test("store bytes with their metadata and tags and read them back") {
                withBucket { _, bucket ->
                    val options = PutOptions(
                        metadata = Metadata.of(mapOf(OWNER to NETWORK)),
                        tags = listOf(Tag(key = "team", value = "net ops")),
                    )

                    bucket.objects.put(KEY, Body.Bytes(CONTENT, YAML), options).value()

                    val stored = bucket.objects.get(KEY).value()
                    stored.content shouldBe CONTENT
                    stored.head.mediaType shouldBe YAML
                    stored.head.metadata shouldBe options.metadata
                    bucket.tagging.tags(KEY).value() shouldBe options.tags
                }
            }

            test("stream a large object aws-chunked with a trailing checksum and read it as a stream") {
                withBucket { _, bucket ->
                    val content = large()
                    val body = Body.Stream(length = content.size.toLong()) { piecesOf(content) }

                    bucket.objects.put(KEY, body, PutOptions(checksum = ChecksumAlgorithm.Crc32)).value()

                    val size = bucket.objects.read(
                        KEY,
                    ) { _, chunks -> chunks.fold(0) { total, chunk -> total + chunk.size } }
                    size.value() shouldBe LARGE
                    bucket.contentOf(KEY) shouldBe content
                }
            }

            test("keep the checksum it was given and read a range") {
                withBucket { _, bucket ->
                    val sha = ChecksumAlgorithm.Sha256.checksum(CONTENT)
                    val options = PutOptions(checksum = ChecksumAlgorithm.Sha256)
                    bucket.objects.put(KEY, Body.Bytes(CONTENT), options).value()

                    val head = bucket.objects.head(KEY).value()
                    val range = bucket.objects.get(KEY, GetOptions(range = 0L..UNITS_END)).value()

                    head.size shouldBe CONTENT.size.toLong()
                    head.checksums.filter { checksum -> checksum.algorithm == sha.algorithm }.forEach { checksum ->
                        checksum shouldBe sha
                    }
                    range.content shouldBe "units".encodeToByteString()
                }
            }

            test("refuse to overwrite an object that is only to be created and report a missing one") {
                withBucket { _, bucket ->
                    val createOnly = PutOptions(isCreateOnly = true)
                    val missing = ObjectKey.parse("missing")
                    bucket.objects.put(KEY, Body.Bytes(CONTENT), createOnly).value()

                    val again = bucket.objects.put(KEY, Body.Bytes(CONTENT), createOnly)

                    again.service().code shouldBe ErrorCode.PreconditionFailed
                    bucket.objects
                        .get(missing)
                        .service()
                        .code shouldBe ErrorCode.NoSuchKey
                    bucket.objects
                        .head(missing)
                        .service()
                        .isNotFound shouldBe true
                }
            }
        }

        context("copying, deleting and listing") {
            test("copy an object with new metadata") {
                withBucket { _, bucket ->
                    bucket.objects.put(KEY, Body.Bytes(CONTENT)).value()
                    val target = ObjectKey.parse("copy/rack 1.yaml")
                    val options = CopyOptions(metadata = Metadata.of(mapOf("copied" to "yes")))

                    bucket.objects.copy(target, CopySource(bucket.name, KEY), options).value()

                    bucket.objects
                        .head(target)
                        .value()
                        .metadata shouldBe options.metadata
                    bucket.contentOf(target) shouldBe CONTENT
                }
            }

            test("delete one object and many at once") {
                withBucket { _, bucket ->
                    val keys = listOf("a", "b", "c").map(ObjectKey::parse)
                    keys.forEach { key -> bucket.objects.put(key, Body.Bytes(CONTENT)).value() }

                    bucket.objects.delete(keys.first()).value()
                    val many = bucket.objects.deleteAll(keys.drop(1).map { key -> ObjectIdentifier(key) }).value()

                    many.deleted.mapNotNull { entry -> entry.key?.value } shouldContainExactly listOf("b", "c")
                    bucket.keys() shouldBe emptyList()
                }
            }

            test("page through keys and fold them by delimiter") {
                withBucket { _, bucket ->
                    val keys = listOf("racks/a b.yaml", "racks/c+d.yaml", "racks/old/e.yaml", "sites/f.yaml")
                    keys.forEach { key -> bucket.objects.put(ObjectKey.parse(key), Body.Bytes(CONTENT)).value() }
                    val options = ListOptions(prefix = "racks/", delimiter = "/", pageSize = 1)

                    val folded = bucket.objects.list(options).values()

                    bucket.keys() shouldContainExactly keys
                    val listed = folded.filterIsInstance<ListEntry.Object>()
                    listed.map { entry -> entry.summary.key.value } shouldBe listOf("racks/a b.yaml", "racks/c+d.yaml")
                    folded.filterIsInstance<ListEntry.Prefix>().map { entry -> entry.prefix } shouldBe listOf(
                        "racks/old/",
                    )
                }
            }

            test("list the versions of a versioned bucket") {
                withBucket { _, bucket ->
                    val versioning = bucket.settings.storage.versioning
                    versioning.put(VersioningConfiguration(status = VersioningStatus.Enabled)).value()
                    bucket.objects.put(KEY, Body.Bytes(CONTENT)).value()
                    bucket.objects.put(KEY, Body.Bytes("units: 43".encodeToByteString())).value()

                    val versions = bucket.objects.versions(ListOptions(pageSize = 1)).values()

                    val found = versions.filterIsInstance<VersionEntry.Version>()
                    found.map { entry -> entry.version.key } shouldBe listOf(KEY, KEY)
                    val configuration = versioning.get().value()
                    configuration.status shouldBe VersioningStatus.Enabled
                }
            }
        }

        context("uploads, tags and presigned requests") {
            test("upload an object in parts and complete it") {
                withBucket { _, bucket ->
                    val content = large()
                    val upload = bucket.uploads.start(KEY).value()
                    val first = Body.Bytes(content.substring(startIndex = 0, endIndex = PART))
                    val second = Body.Bytes(content.substring(startIndex = PART, endIndex = content.size))

                    val parts: List<UploadedPart> = listOf(
                        upload.uploadPart(PartNumber.of(1), first).value(),
                        upload.uploadPart(PartNumber.of(2), second).value(),
                    )
                    val listed = upload.parts().values()
                    listed.map { part -> part.partNumber } shouldBe listOf(1, 2)
                    upload.complete(parts).value()

                    bucket.contentOf(KEY) shouldBe content
                }
            }

            test("tag and untag an object") {
                withBucket { _, bucket ->
                    val tags = listOf(Tag(key = "a", value = "b"))
                    bucket.objects.put(KEY, Body.Bytes(CONTENT)).value()

                    bucket.tagging.tag(KEY, tags).value()
                    bucket.tagging.tags(KEY).value() shouldBe tags
                    bucket.tagging.untag(KEY).value()

                    bucket.tagging.tags(KEY).value() shouldBe emptyList()
                }
            }

            test("read an object through a presigned URL") {
                withBucket { _, bucket ->
                    bucket.objects.put(KEY, Body.Bytes(CONTENT)).value()
                    val presigned = bucket.presigner.get(KEY, expiresIn = 1.minutes).value()

                    val response = HttpClient.newHttpClient().use { http ->
                        val builder = HttpRequest.newBuilder(URI.create(presigned.url))
                        val request = builder.GET().build()
                        http.send(request, HttpResponse.BodyHandlers.ofByteArray())
                    }

                    response.statusCode() shouldBe HTTP_OK
                    ByteString(response.body()) shouldBe CONTENT
                }
            }
        }

        context("TLS") {
            test("write and read an object over HTTPS with the certificates of a private authority") {
                TestClients.secured(Servers.secured()).use { client ->
                    val name = TestClients.bucket()
                    client.buckets.create(name).value()
                    val bucket = client.bucket(name)

                    bucket.objects.put(KEY, Body.Bytes(CONTENT)).value()

                    bucket.contentOf(KEY) shouldBe CONTENT
                }
            }
        }
    }
})

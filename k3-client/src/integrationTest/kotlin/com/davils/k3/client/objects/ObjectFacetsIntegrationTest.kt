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

import com.davils.k3.client.bucket.BucketCreation
import com.davils.k3.client.fixture.failure
import com.davils.k3.client.fixture.isNotFound
import com.davils.k3.client.fixture.isUnsupported
import com.davils.k3.client.fixture.service
import com.davils.k3.client.fixture.value
import com.davils.k3.client.fixture.withBucket
import com.davils.k3.client.fixture.withClient
import com.davils.k3.client.lambda.LambdaResponse
import com.davils.k3.core.contract.lock.ObjectRetention
import com.davils.k3.core.contract.restore.RestoreRequest
import com.davils.k3.core.contract.select.CsvInput
import com.davils.k3.core.contract.select.CsvOutput
import com.davils.k3.core.contract.select.InputSerialization
import com.davils.k3.core.contract.select.OutputSerialization
import com.davils.k3.core.contract.select.SelectRequest
import com.davils.k3.core.contract.select.SelectStats
import com.davils.k3.core.failure.ErrorCode
import com.davils.k3.core.failure.Failure
import com.davils.k3.core.model.LegalHoldStatus
import com.davils.k3.core.model.ObjectKey
import com.davils.k3.core.model.RetentionMode
import com.davils.k3.core.model.StorageClass
import com.davils.k3.fixture.server.Docker
import com.davils.krypt.core.SecretText
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import kotlinx.coroutines.flow.toList
import kotlinx.io.bytestring.ByteString
import kotlinx.io.bytestring.encodeToByteString
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import kotlin.time.Clock
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.minutes

private const val HTTP_OK: Int = 200
private const val HTTP_NO_CONTENT: Int = 204
private const val SELECT_ALL: String = "SELECT s.name FROM S3Object s WHERE CAST(s.units AS INT) > 30"

private val KEY: ObjectKey = ObjectKey.parse("racks/rack 1.yaml")
private val RACKS: ObjectKey = ObjectKey.parse("racks.csv")
private val CONTENT: ByteString = "units: 42".encodeToByteString()
private val CSV: ByteString = linesOf("name,units", "rack-1,42", "rack-2,24")
private val SELECTED: ByteString = linesOf("rack-1")

private val selection = SelectRequest(
    expression = SELECT_ALL,
    expressionType = "SQL",
    inputSerialization = InputSerialization(csv = CsvInput(fileHeaderInfo = "USE")),
    outputSerialization = OutputSerialization(csv = CsvOutput()),
)

private fun linesOf(vararg lines: String): ByteString =
    lines.joinToString(separator = "\n", postfix = "\n").encodeToByteString()

private fun send(url: String, method: String, body: ByteString = ByteString()): HttpResponse<ByteArray> =
    HttpClient.newHttpClient().use { http ->
        val publisher = HttpRequest.BodyPublishers.ofByteArray(body.toByteArray())
        val builder = HttpRequest.newBuilder(URI.create(url))
        val request = builder.method(method, publisher).build()
        http.send(request, HttpResponse.BodyHandlers.ofByteArray())
    }

class ObjectFacetsIntegrationTest : FunSpec({
    context("RustFS").config(enabledIf = { Docker.isAvailable }) {
        context("locks") {
            test("retain an object in governance mode and hold it legally") {
                withBucket(BucketCreation(isObjectLockEnabled = true)) { _, bucket ->
                    bucket.objects.put(KEY, Body.Bytes(CONTENT)).value()
                    val retention = ObjectRetention(RetentionMode.Governance, Clock.System.now() + 1.days)

                    bucket.locks.retain(KEY, retention).value()
                    bucket.locks.hold(KEY, LegalHoldStatus.On).value()

                    bucket.locks
                        .retention(KEY)
                        .value()
                        .mode shouldBe RetentionMode.Governance
                    bucket.locks.legalHold(KEY).value() shouldBe LegalHoldStatus.On
                    bucket.locks.hold(KEY, LegalHoldStatus.Off).value()
                }
            }
        }

        context("access") {
            test("grant a canned access control list") {
                withBucket { _, bucket ->
                    bucket.objects.put(KEY, Body.Bytes(CONTENT)).value()

                    bucket.access.grant(KEY, Access.Canned(CannedAcl.Private)).value()
                }
            }

            test("report the policy as malformed while RustFS names a grantee without its id") {
                withBucket { _, bucket ->
                    bucket.objects.put(KEY, Body.Bytes(CONTENT)).value()

                    val policy = bucket.access.policy(KEY)

                    policy.failure().shouldBeInstanceOf<Failure.Malformed>()
                }
            }
        }

        context("storage") {
            test("name the size and the storage class of an object") {
                withBucket { _, bucket ->
                    bucket.objects.put(KEY, Body.Bytes(CONTENT)).value()

                    val attributes = bucket.storage.attributes(KEY).value()

                    attributes.objectSize shouldBe CONTENT.size.toLong()
                    attributes.storageClass shouldBe StorageClass.Standard
                }
            }

            test("refuse to restore an object that is not archived") {
                withBucket { _, bucket ->
                    bucket.objects.put(KEY, Body.Bytes(CONTENT)).value()

                    val restored = bucket.storage.restore(KEY, RestoreRequest(days = 1))

                    restored.service().code shouldBe ErrorCode.InvalidObjectState
                }
            }

            test("stream the rows a query picks from a CSV object, then its statistics and its end") {
                withBucket { _, bucket ->
                    bucket.objects.put(RACKS, Body.Bytes(CSV)).value()
                    val scanned = CSV.size.toLong()

                    val events = bucket.storage.select(RACKS, selection) { stream -> stream.toList() }.value()

                    events shouldBe listOf(
                        SelectEvent.Records(SELECTED),
                        SelectEvent.Stats(
                            SelectStats(
                                bytesScanned = scanned,
                                bytesProcessed = scanned,
                                bytesReturned = SELECTED.size.toLong(),
                            ),
                        ),
                        SelectEvent.End,
                    )
                }
            }
        }

        context("operations RustFS refuses") {
            test("find no torrent") {
                withBucket { _, bucket ->
                    bucket.objects.put(RACKS, Body.Bytes(CSV)).value()

                    bucket.storage
                        .torrent(RACKS)
                        .service()
                        .code shouldBe ErrorCode.NoSuchKey
                }
            }

            test("leave an object where it was when a rename is not implemented") {
                withBucket { _, bucket ->
                    bucket.objects.put(RACKS, Body.Bytes(CSV)).value()

                    val renamed = bucket.objects.rename(key = ObjectKey.parse("renamed.csv"), source = RACKS)

                    renamed.isUnsupported() shouldBe true

                    bucket.objects
                        .head(RACKS)
                        .value()
                        .size shouldBe CSV.size.toLong()
                }
            }

            test("refuse the response of an object lambda as a request to no valid bucket") {
                withClient { client ->
                    val response = LambdaResponse(route = "route", token = SecretText.of("token"))

                    val answered = client.objectLambda.respond(response)

                    answered.service().code shouldBe ErrorCode.InvalidBucketName
                }
            }
        }

        context("presigned requests") {
            test("write, inspect and delete an object without credentials") {
                withBucket { _, bucket ->
                    val put = bucket.presigner.put(KEY, expiresIn = 1.minutes).value()
                    val head = bucket.presigner.head(KEY, expiresIn = 1.minutes).value()
                    val delete = bucket.presigner.delete(KEY, expiresIn = 1.minutes).value()

                    send(url = put.url, method = "PUT", body = CONTENT).statusCode() shouldBe HTTP_OK
                    send(url = head.url, method = "HEAD").statusCode() shouldBe HTTP_OK
                    send(url = delete.url, method = "DELETE").statusCode() shouldBe HTTP_NO_CONTENT

                    bucket.objects.head(KEY).isNotFound() shouldBe true
                }
            }
        }
    }
})

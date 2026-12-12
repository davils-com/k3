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

import com.davils.k3.auth.credentials.staticCredentials
import com.davils.k3.client.fixture.credentials
import com.davils.k3.client.fixture.tlsContext
import com.davils.k3.core.endpoint.Addressing
import com.davils.k3.core.endpoint.Endpoint
import com.davils.k3.core.model.Region
import com.davils.knot.environment.environment
import com.davils.kore.core.validation.report.ValidationException
import com.davils.kore.core.validation.violation.ViolationCode
import com.davils.krypt.tls.TlsRole
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldContainExactlyInAnyOrder
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

private const val LOCAL: String = "http://localhost:9000"

private const val DEFAULT_ATTEMPTS: Int = 4

private fun codesOf(configure: ClientBuilder.() -> Unit): List<ViolationCode> {
    val failure = shouldThrow<ValidationException> { client(configure) }
    return failure.report.errors.map { violation -> violation.code }
}

class ClientConfigurationTest : FunSpec({
    context("defaults") {
        test("talk to S3 on AWS in us-east-1 with sensible limits") {
            val context = tlsContext()
            client {
                credentials = staticCredentials(credentials())
                tls = context
            }.use { client ->
                val configuration = client.configuration
                configuration.endpoint shouldBe Endpoint.aws(Region.UsEast1)
                configuration.region shouldBe Region.UsEast1
                configuration.addressing shouldBe Addressing.Auto
                configuration.name shouldBe "s3"
                configuration.resilience.attempts shouldBe DEFAULT_ATTEMPTS
                configuration.toString() shouldContain "s3.us-east-1.amazonaws.com"
            }
        }
    }

    context("validation") {
        test("report every problem at once") {
            val codes = codesOf {
                name = "not a name!"
                connectTimeout = Duration.ZERO
                socketTimeout = (-1).seconds
                requestTimeout = Duration.ZERO
                maxResponseBytes = 0
                endpoint = Endpoint.parse("http://s3.example.com")
                resilience { attempts = 11 }
            }

            codes shouldContainExactlyInAnyOrder listOf(
                ViolationCodes.INVALID_NAME,
                ViolationCodes.INVALID_DURATION,
                ViolationCodes.INVALID_DURATION,
                ViolationCodes.INVALID_DURATION,
                ViolationCodes.INVALID_SIZE,
                ViolationCodes.CREDENTIALS_REQUIRED,
                ViolationCodes.PLAIN_HTTP,
                ViolationCodes.INVALID_SIZE,
            )
        }

        test("allow plain http only when asked, and for a remote host only when asked twice") {
            val local = Endpoint.parse("http://127.0.0.1:9000")
            val remote = Endpoint.parse("http://s3.example.com")
            val base: ClientBuilder.() -> Unit = { credentials = staticCredentials(credentials()) }
            codesOf {
                base()
                endpoint = local
            } shouldBe listOf(ViolationCodes.PLAIN_HTTP)
            codesOf {
                base()
                endpoint = remote
                isPlainHttpAllowed = true
            } shouldBe listOf(ViolationCodes.PLAIN_HTTP)
            client {
                base()
                endpoint = local
                isPlainHttpAllowed = true
            }.close()
            client {
                base()
                endpoint = remote
                isPlainHttpAllowed = true
                isRemotePlainHttpAllowed = true
            }.close()
        }

        test("require a strict TLS context for https and none for http") {
            val base: ClientBuilder.() -> Unit = { credentials = staticCredentials(credentials()) }
            val server = tlsContext(role = TlsRole.Server)
            val pinned = tlsContext { serverName = "s3.amazonaws.com" }
            val unverified = tlsContext { isHostnameVerified = false }
            val system = tlsContext(isSystemIncluded = true)
            val plain = tlsContext()
            codesOf(base) shouldBe listOf(ViolationCodes.TLS_REQUIRED)
            codesOf {
                base()
                tls = server
            } shouldBe listOf(ViolationCodes.TLS_MISMATCH)
            codesOf {
                base()
                tls = pinned
            } shouldBe listOf(ViolationCodes.TLS_MISMATCH)
            codesOf {
                base()
                tls = unverified
            } shouldBe listOf(ViolationCodes.TLS_UNVERIFIED)
            codesOf {
                base()
                tls = system
            } shouldBe listOf(ViolationCodes.SYSTEM_TRUST)
            codesOf {
                base()
                endpoint = Endpoint.parse(LOCAL)
                isPlainHttpAllowed = true
                tls = plain
            } shouldBe listOf(ViolationCodes.TLS_MISMATCH)
        }

        test("refuse changes after the client was built") {
            val builder = ClientBuilder()
            builder.credentials = staticCredentials(credentials())
            builder.endpoint = Endpoint.parse(LOCAL)
            builder.isPlainHttpAllowed = true
            builder.build()
            shouldThrow<IllegalStateException> { builder.name = "other" }
        }
    }

    context("environment") {
        test("read the region, the endpoint and the credentials of the variables") {
            val variables = environment {
                layer(
                    mapOf(
                        "AWS_REGION" to " eu-central-1 ",
                        "AWS_ENDPOINT_URL_S3" to LOCAL,
                        "AWS_ACCESS_KEY_ID" to "AKIA",
                        "AWS_SECRET_ACCESS_KEY" to "secret",
                    ),
                )
            }
            client {
                environment(variables)
                isPlainHttpAllowed = true
            }.use { client ->
                client.configuration.region shouldBe Region.EuCentral1
                client.configuration.endpoint shouldBe Endpoint.parse(LOCAL)
                client.configuration.credentials.shouldNotBeNull()
            }
        }

        test("fall back to the second variables and keep what does not parse") {
            val fallbacks = environment {
                layer(mapOf("AWS_DEFAULT_REGION" to "eu-west-1", "AWS_ENDPOINT_URL" to "http://127.0.0.1:9000"))
            }
            val broken = environment { layer(mapOf("AWS_REGION" to "no region", "AWS_ENDPOINT_URL_S3" to "ftp://x")) }
            val given = staticCredentials(credentials())
            client {
                credentials = given
                environment(fallbacks)
                isPlainHttpAllowed = true
            }.use { client ->
                client.configuration.region shouldBe Region.EuWest1
                client.configuration.credentials shouldBe given
            }
            val context = tlsContext()
            client {
                environment(broken)
                tls = context
            }.use { client ->
                client.configuration.region shouldBe Region.UsEast1
                client.configuration.endpoint shouldBe Endpoint.aws(Region.UsEast1)
            }
        }
    }
})

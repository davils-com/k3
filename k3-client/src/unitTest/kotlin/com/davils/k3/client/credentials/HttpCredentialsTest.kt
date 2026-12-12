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

package com.davils.k3.client.credentials

import com.davils.k3.auth.credentials.Credentials
import com.davils.k3.auth.credentials.staticCredentials
import com.davils.k3.client.fixture.S3Mock
import com.davils.k3.client.fixture.credentials
import com.davils.k3.client.fixture.tlsContext
import com.davils.k3.core.endpoint.Endpoint
import com.davils.k3.core.failure.Failure
import com.davils.k3.core.model.Region
import com.davils.knot.environment.environment
import com.davils.kore.core.outcome.Outcome
import com.davils.kore.core.validation.report.ValidationException
import com.davils.krypt.core.SecretText
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import io.kotest.matchers.string.shouldNotContain
import io.kotest.matchers.types.shouldBeInstanceOf
import java.io.IOException
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

private const val ROLE: String = "arn:aws:iam::123456789012:role/reader"
private const val ISSUED_KEY: String = "ASIAISSUED"
private const val ISSUED_PRIVATE: String = "issued-secret"
private const val EXPIRATION: String = "2099-01-01T00:00:00Z"
private const val IMDS_SESSION: String = "imds-token"
private const val FORBIDDEN: Int = 403
private const val NO_USABLE: String = "no usable"
private const val AUTHORIZATION: String = "authorization"
private const val IMDS_HOST: String = "169.254.169.254"
private const val FULL_URI: String = "AWS_CONTAINER_CREDENTIALS_FULL_URI"

private fun stsXml(root: String, result: String): String =
    "<$root xmlns=\"https://sts.amazonaws.com/doc/2011-06-15/\"><$result><Credentials>" +
        "<AccessKeyId>$ISSUED_KEY</AccessKeyId><SecretAccessKey>$ISSUED_PRIVATE</SecretAccessKey>" +
        "<SessionToken>issued-token</SessionToken><Expiration>$EXPIRATION</Expiration>" +
        "</Credentials></$result></$root>"

private val assumed = stsXml(root = "AssumeRoleResponse", result = "AssumeRoleResult")
private val webIdentity = stsXml(root = "AssumeRoleWithWebIdentityResponse", result = "AssumeRoleWithWebIdentityResult")

private fun served(code: String = "Success"): String =
    """{"Code":"$code","AccessKeyId":"$ISSUED_KEY","SecretAccessKey":"$ISSUED_PRIVATE",""" +
        """"Token":"t","Expiration":"$EXPIRATION","LastUpdated":"x"}"""

private fun Outcome<Credentials, Failure.Credentials>.issued(): Credentials =
    shouldBeInstanceOf<Outcome.Success<Credentials>>().value

private fun Outcome<Credentials, Failure.Credentials>.refused(): Failure.Credentials =
    shouldBeInstanceOf<Outcome.Failure<Failure.Credentials>>().failure

private fun role(mock: S3Mock, configure: RoleBuilder.() -> Unit = {}): HttpCredentials = assumeRole(mock.engine) {
    roleArn = ROLE
    identity = RoleIdentity.Credentials(staticCredentials(credentials()))
    configure()
}

private suspend fun HttpCredentials.reason(): String = resolve().refused().reason

private fun roleConfiguration(): RoleConfiguration {
    val builder = RoleBuilder()
    builder.roleArn = ROLE
    builder.identity = RoleIdentity.Credentials(staticCredentials(credentials()))
    return builder.build()
}

private fun tokenOf(text: String): TokenSource = TokenSource { Outcome.Success(SecretText.of(text)) }

class HttpCredentialsTest : FunSpec({
    context("assume role") {
        test("assumes a role with a signed request to STS and caches the credentials") {
            val mock = S3Mock()
            mock.reply(body = assumed)
            val credentials = role(mock) {
                externalId = "partner-1"
                duration = 2.hours
            }
            val issued = credentials.resolve().issued()
            issued.accessKeyId shouldBe ISSUED_KEY
            issued.expiration shouldBe Instant.parse(EXPIRATION)
            credentials.resolve().issued().accessKeyId shouldBe ISSUED_KEY
            mock.requests.size shouldBe 1
            mock.last.host shouldBe "sts.us-east-1.amazonaws.com"
            mock.last.method shouldBe "POST"
            mock.last.text shouldContain "Action=AssumeRole"
            mock.last.text shouldContain "ExternalId=partner-1"
            mock.last.text shouldContain "DurationSeconds=7200"
            mock.last.text shouldContain "RoleSessionName=k3"
            mock.last.header(AUTHORIZATION) shouldContain "/us-east-1/sts/aws4_request"
            credentials.toString() shouldBe "HttpCredentials(sts)"
            credentials.close()
        }

        test("exchanges a web identity token without signing") {
            val mock = S3Mock()
            mock.reply(body = webIdentity)
            val credentials = assumeRole(mock.engine) {
                roleArn = ROLE
                identity = RoleIdentity.WebIdentity(tokenOf("jwt-token"))
                externalId = "ignored"
                region = Region.EuCentral1
            }
            credentials.resolve().issued().accessKeyId shouldBe ISSUED_KEY
            mock.last.host shouldBe "sts.eu-central-1.amazonaws.com"
            mock.last.text shouldContain "Action=AssumeRoleWithWebIdentity"
            mock.last.text shouldContain "WebIdentityToken=jwt-token"
            mock.last.text shouldNotContain "ExternalId"
            mock.last.header(AUTHORIZATION).shouldBeNull()
        }

        test("fails when STS refuses, answers nonsense or the identity has nothing to offer") {
            val mock = S3Mock()
            mock.reply(status = FORBIDDEN, body = "<ErrorResponse/>")
            role(mock).reason() shouldContain "403"
            mock.reply(body = "<AssumeRoleResponse/>")
            role(mock).reason() shouldContain NO_USABLE
            mock.reply(body = "nonsense")
            role(mock).reason() shouldContain NO_USABLE
            val failing = RoleIdentity.WebIdentity { Outcome.Failure(Failure.Credentials("no token")) }
            val withoutToken = assumeRole(mock.engine) {
                roleArn = ROLE
                identity = failing
            }
            withoutToken.reason() shouldBe "no token"
            val broken = S3Mock()
            broken.replyWith { throw IOException("down") }
            role(broken).reason() shouldContain "could not be reached"
        }

        test("checks the description of a role") {
            shouldThrow<ValidationException> { assumeRole {} }
            shouldThrow<ValidationException> { assumeRole(S3Mock().engine) { roleArn = ROLE } }
            shouldThrow<ValidationException> { role(S3Mock()) { roleArn = "arn:aws:s3:::bucket" } }
            shouldThrow<ValidationException> { role(S3Mock()) { sessionName = "a" } }
            shouldThrow<ValidationException> { role(S3Mock()) { duration = 1.minutes } }
            shouldThrow<ValidationException> { role(S3Mock()) { externalId = "x" } }
            shouldThrow<ValidationException> { role(S3Mock()) { timeout = (-1).minutes } }
            shouldThrow<ValidationException> { role(S3Mock()) { endpoint = Endpoint.parse("http://localhost:9000") } }
            val plain = role(S3Mock()) {
                endpoint = Endpoint.parse("http://localhost:9000")
                isPlainHttpAllowed = true
            }
            plain.name shouldBe "sts"
            val configuration = roleConfiguration()
            configuration.toString() shouldContain ROLE
            configuration.identity.shouldNotBeNull().toString() shouldBe "RoleIdentity.Credentials"
            RoleIdentity.WebIdentity(tokenOf("x")).toString() shouldBe "RoleIdentity.WebIdentity"
        }
    }

    context("instance") {
        test("reads the credentials of the role of the instance through IMDSv2") {
            val mock = S3Mock()
            mock.reply(body = IMDS_SESSION)
            mock.reply(body = "reader\n")
            mock.reply(body = served())
            val credentials = instanceCredentials(mock.engine) {}
            credentials.resolve().issued().accessKeyId shouldBe ISSUED_KEY
            mock.requests[0].method shouldBe "PUT"
            mock.requests[0].path shouldBe "/latest/api/token"
            mock.requests[0].header("x-aws-ec2-metadata-token-ttl-seconds") shouldBe "21600"
            mock.requests[1].header("x-aws-ec2-metadata-token") shouldBe IMDS_SESSION
            mock.last.path shouldBe "/latest/meta-data/iam/security-credentials/reader"
            mock.last.host shouldBe IMDS_HOST
            credentials.toString() shouldBe "HttpCredentials(imds)"
        }

        test("fails without a token, a role or successful credentials") {
            val mock = S3Mock()
            mock.reply(body = " ")
            instanceCredentials(mock.engine) {}.reason() shouldContain "token"
            mock.reply(body = IMDS_SESSION)
            mock.reply(body = "bad role!")
            instanceCredentials(mock.engine) {}.reason() shouldContain "role"
            mock.reply(body = IMDS_SESSION)
            mock.reply(body = "reader")
            mock.reply(body = served(code = "Failure"))
            instanceCredentials(mock.engine) {}.reason() shouldContain NO_USABLE
        }

        test("checks the description of the instance metadata service") {
            shouldThrow<ValidationException> { instanceCredentials(S3Mock().engine) { tokenLifetime = 7.hours } }
            val configuration = InstanceBuilder().build()
            configuration.toString() shouldContain IMDS_HOST
            configuration.endpoint.toString() shouldContain IMDS_HOST
        }
    }

    context("container") {
        test("reads the credentials of a relative URI with the authorization of the environment") {
            val mock = S3Mock()
            mock.reply(body = served())
            val credentials = containerCredentials(mock.engine) {
                environment = environment {
                    layer(
                        mapOf(
                            "AWS_CONTAINER_CREDENTIALS_RELATIVE_URI" to "/v2/credentials/abc",
                            "AWS_CONTAINER_AUTHORIZATION_TOKEN" to "auth-1",
                        ),
                    )
                }
            }
            credentials.resolve().issued().accessKeyId shouldBe ISSUED_KEY
            mock.last.host shouldBe "169.254.170.2"
            mock.last.path shouldBe "/v2/credentials/abc"
            mock.last.header(AUTHORIZATION) shouldBe "auth-1"
            credentials.toString() shouldBe "HttpCredentials(container)"
        }

        test("reads a full URI with the authorization of a token source") {
            val mock = S3Mock()
            mock.reply(body = served())
            val credentials = containerCredentials(mock.engine) {
                environment = environment {
                    layer(mapOf(FULL_URI to "http://169.254.170.23/v1/credentials"))
                }
                authorization = tokenOf("pod-token")
            }
            credentials.resolve().issued().accessKeyId shouldBe ISSUED_KEY
            mock.last.host shouldBe "169.254.170.23"
            mock.last.header(AUTHORIZATION) shouldBe "pod-token"
            val failing = containerCredentials(mock.engine) {
                environment = environment {
                    layer(
                        mapOf(FULL_URI to "https://creds.example"),
                    )
                }
                authorization = TokenSource { Outcome.Failure(Failure.Credentials("no pod token")) }
            }
            failing.resolve().refused().reason shouldBe "no pod token"
        }

        test("refuses an untrusted or missing endpoint without sending anything") {
            val mock = S3Mock()
            val untrusted = containerCredentials(mock.engine) {
                environment = environment {
                    layer(
                        mapOf(FULL_URI to "http://evil.example/c"),
                    )
                }
            }
            untrusted.resolve().refused().reason shouldContain "AWS_CONTAINER_CREDENTIALS"
            val unset = containerCredentials(mock.engine) { environment = environment {} }
            unset.resolve().refused()
            mock.requests.size shouldBe 0
            mock.reply(body = "{")
            val broken = containerCredentials(mock.engine) {
                environment = environment { layer(mapOf("AWS_CONTAINER_CREDENTIALS_RELATIVE_URI" to "/c")) }
            }
            broken.resolve().refused()
            shouldThrow<ValidationException> { containerCredentials(mock.engine) { timeout = (-1).minutes } }
            val described = ContainerBuilder().build()
            described.toString() shouldContain "timeout"
            containerCredentials(mock.engine) { environment = environment {} }.close()
        }
    }

    test("builds the transports of the JVM, with and without TLS") {
        val context = tlsContext()
        assumeRole {
            roleArn = ROLE
            identity = RoleIdentity.Credentials(staticCredentials(credentials()))
            tls = context
        }.close()
        instanceCredentials().close()
        containerCredentials().close()
    }

    test("reads public configurations") {
        val configuration = ContainerBuilder().build()
        configuration.authorization.shouldBeNull()
        configuration.tls.shouldBeNull()
        InstanceBuilder().build().tokenLifetime shouldBe 6.hours
        val role = roleConfiguration()
        role.endpoint.shouldNotBeNull()
        role.sessionName shouldBe "k3"
    }
})

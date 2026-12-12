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

package com.davils.k3.client.lambda

import com.davils.k3.client.fixture.S3Mock
import com.davils.k3.client.fixture.failure
import com.davils.k3.client.fixture.mockClient
import com.davils.k3.client.fixture.success
import com.davils.k3.client.fixture.tlsContext
import com.davils.k3.client.objects.Body
import com.davils.k3.core.endpoint.Endpoint
import com.davils.k3.core.model.Metadata
import com.davils.k3.core.model.Region
import com.davils.kapi.runtime.core.negotiation.MediaType
import com.davils.krypt.core.SecretText
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import io.kotest.matchers.string.shouldNotContain
import kotlinx.io.bytestring.encodeToByteString

private const val ROUTE: String = "io-1234"
private const val OUTPUT_PASS: String = "secret-token"
private const val NOT_FOUND: Int = 404
private const val NO_STATUS: Int = 99
private const val TOO_HIGH: Int = 600
private const val LONG_HEADER: Int = 2_049

private fun response(
    status: Int = LambdaResponse.OK,
    errorCode: String? = null,
    errorMessage: String? = null,
    body: Body = Body.Bytes("hi".encodeToByteString(), MediaType.parseOrNull("text/plain")),
) = LambdaResponse(
    route = ROUTE,
    token = SecretText.of(OUTPUT_PASS),
    body = body,
    status = status,
    errorCode = errorCode,
    errorMessage = errorMessage,
    metadata = Metadata.of(mapOf("stage" to "x")),
)

class ObjectLambdaTest : FunSpec({
    test("sends the answer of a function to the configured endpoint") {
        val mock = S3Mock()
        mock.reply()
        val lambda = mockClient(mock).objectLambda
        lambda.respond(response()).success()
        mock.last.method shouldBe "POST"
        mock.last.path shouldBe "/WriteGetObjectResponse"
        mock.last.header("x-amz-request-route") shouldBe ROUTE
        mock.last.header("x-amz-request-token") shouldBe OUTPUT_PASS
        mock.last.header("x-amz-fwd-status") shouldBe "200"
        mock.last.header("x-amz-fwd-header-Content-Type") shouldBe "text/plain"
        mock.last.header("x-amz-meta-stage") shouldBe "x"
        mock.last.header("x-amz-checksum-crc32c").shouldNotBeNull()
        mock.last.header("x-amz-fwd-error-code").shouldBeNull()
        mock.last.header("authorization") shouldContain "/s3-object-lambda/aws4_request"
        lambda.toString() shouldContain "localhost"
    }

    test("sends to the endpoint the route names on AWS, with the error of the function") {
        val mock = S3Mock()
        mock.reply()
        val context = tlsContext()
        val lambda = mockClient(mock) {
            endpoint = Endpoint.aws(Region.EuCentral1)
            region = Region.EuCentral1
            isPlainHttpAllowed = false
            tls = context
        }.objectLambda
        lambda.respond(response(status = NOT_FOUND, errorCode = "NoSuchKey", errorMessage = "gone")).success()
        mock.last.host shouldBe "$ROUTE.s3-object-lambda.eu-central-1.amazonaws.com"
        mock.last.header("x-amz-fwd-error-code") shouldBe "NoSuchKey"
        mock.last.header("x-amz-fwd-error-message") shouldBe "gone"
    }

    test("never retries an answer once it was sent") {
        val mock = S3Mock()
        mock.reply(status = 500)
        val lambda = mockClient(mock).objectLambda
        lambda.respond(response(body = Body.Bytes("x".encodeToByteString()))).failure()
        mock.requests.size shouldBe 1
    }

    test("checks and describes a response") {
        val pass = SecretText.of(OUTPUT_PASS)
        shouldThrow<IllegalArgumentException> { LambdaResponse(route = "bad route", token = pass) }
        shouldThrow<IllegalArgumentException> { response(status = NO_STATUS) }
        shouldThrow<IllegalArgumentException> { response(status = TOO_HIGH) }
        shouldThrow<IllegalArgumentException> { response(errorCode = "x".repeat(LONG_HEADER)) }
        shouldThrow<IllegalArgumentException> { response(errorCode = " ") }
        shouldThrow<IllegalArgumentException> { response(errorMessage = "line\nbreak") }
        val described = LambdaResponse(route = ROUTE, token = SecretText.of(OUTPUT_PASS)).toString()
        described shouldContain ROUTE
        described shouldNotContain OUTPUT_PASS
    }
})

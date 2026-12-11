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

package com.davils.k3.auth.signing

import com.davils.k3.auth.fixture.AwsExamples
import com.davils.k3.auth.fixture.text
import com.davils.k3.auth.request.HttpRequest
import com.davils.k3.auth.request.Method
import com.davils.k3.auth.request.QueryParameter
import com.davils.k3.auth.signing.internal.SigningKeys
import com.davils.k3.core.model.Region
import com.davils.krypt.core.SecretText
import com.davils.krypt.core.encoding.Hex
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import io.kotest.matchers.string.shouldContain
import io.kotest.matchers.string.shouldNotContain
import io.kotest.matchers.string.shouldStartWith
import kotlinx.io.bytestring.ByteString
import kotlinx.io.bytestring.encodeToByteString
import kotlin.time.Duration
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.seconds

private const val OBJECT: String = "test.txt"
private const val CHUNK: Int = 65_536
private const val TAIL: Int = 1_024
private const val DECODED: Long = 66_560
private const val ENCODED: Long = 66_824
private const val LETTER: Byte = 'a'.code.toByte()
private const val SESSION: String = "token"

private val signer = SigV4(Region.UsEast1)

private suspend fun signed(request: HttpRequest, payload: Payload = Payload.Unsigned) =
    signer.sign(request = request, credentials = AwsExamples.credentials, at = AwsExamples.moment, payload = payload)

private suspend fun presigned(request: HttpRequest, expiresIn: Duration) = signer.presign(
    request = request,
    credentials = AwsExamples.credentials,
    at = AwsExamples.moment,
    expiresIn = expiresIn,
)

private fun ByteString.head(): String = text().substringBefore("\r\n")

class SigV4Test : FunSpec({
    context("the examples of the AWS documentation") {
        test("sign a ranged GET of an object") {
            val request = HttpRequest(
                method = Method.Get,
                target = AwsExamples.virtual(OBJECT),
                headers = mapOf("Range" to "bytes=0-9"),
            )
            val signed = signed(request, Payload.Hashed.Empty)

            signed.signature shouldBe "f0e8bdb87c964420e857bd35b5d6ed310bd44f0170aba48dd91039c6036bdb41"
            signed.request.headers["authorization"] shouldBe "AWS4-HMAC-SHA256 " +
                "Credential=AKIAIOSFODNN7EXAMPLE/20130524/us-east-1/s3/aws4_request, " +
                "SignedHeaders=host;range;x-amz-content-sha256;x-amz-date, " +
                "Signature=f0e8bdb87c964420e857bd35b5d6ed310bd44f0170aba48dd91039c6036bdb41"
            signed.chunks shouldBe null
            signed.toString() shouldContain "chunked=false"
            signed shouldBe signed(request, Payload.Hashed.Empty)
            signed.hashCode() shouldBe signed(request, Payload.Hashed.Empty).hashCode()
            signed shouldNotBe signed(request, Payload.Unsigned)
            signed shouldNotBe OBJECT
        }

        test("sign a PUT of an object with a hashed body") {
            val request = HttpRequest(
                method = Method.Put,
                target = AwsExamples.virtual("test\$file.text"),
                headers = mapOf(
                    "Date" to "Fri, 24 May 2013 00:00:00 GMT",
                    "x-amz-storage-class" to "REDUCED_REDUNDANCY",
                ),
            )
            val payload = Payload.Hashed.of("Welcome to Amazon S3.".encodeToByteString())

            payload.hash shouldBe "44ce7dd67c959e0d3524ffac1771dfbba87d2b6b4b4e99e42034a8b803f8b072"
            signed(request, payload).signature shouldBe
                "98ad721746da40c64f1a55b78f14c238d841ea1380cd77a1b5971af0ece108bd"
        }

        test("sign a subresource of a bucket") {
            val request = HttpRequest(
                method = Method.Get,
                target = AwsExamples.virtual(),
                query = listOf(QueryParameter("lifecycle")),
            )

            signed(request, Payload.Hashed.Empty).signature shouldBe
                "fea454ca298b7da1c68078a5d1bdbfbbe0d65c699e0f91ac7a200a0136783543"
        }

        test("sign a listing with its parameters in any order") {
            val request = HttpRequest(
                method = Method.Get,
                target = AwsExamples.virtual(),
                query = listOf(
                    QueryParameter(name = "prefix", value = "J"),
                    QueryParameter(name = "max-keys", value = "2"),
                ),
            )

            signed(request, Payload.Hashed.Empty).signature shouldBe
                "34b48302e7b5fa45bde8084f4b7868a86f0a534bc59db6670ed5711ef69dc6f7"
        }

        test("presign a GET for a day") {
            val presigned = presigned(HttpRequest(Method.Get, AwsExamples.virtual(OBJECT)), 1.days)

            presigned.url shouldStartWith
                "https://examplebucket.s3.amazonaws.com/test.txt?X-Amz-Algorithm=AWS4-HMAC-SHA256"
            presigned.url shouldContain
                "X-Amz-Credential=AKIAIOSFODNN7EXAMPLE%2F20130524%2Fus-east-1%2Fs3%2Faws4_request"
            presigned.url shouldContain
                "X-Amz-Signature=aeeed9bbccd4d02ee5c0109b86d86835f995330da4c265957d157751f604d404"
            presigned.expiresAt shouldBe AwsExamples.moment + 1.days
            presigned.headers shouldBe emptyMap()
            presigned.method shouldBe Method.Get
            presigned.toString() shouldNotContain "X-Amz-Signature"
            val again = presigned(HttpRequest(Method.Get, AwsExamples.virtual(OBJECT)), 1.days)
            presigned shouldBe again
            presigned.hashCode() shouldBe again.hashCode()
            presigned shouldNotBe presigned(HttpRequest(Method.Get, AwsExamples.virtual(OBJECT)), 2.days)
            presigned shouldNotBe OBJECT
        }

        test("sign an upload in chunks") {
            val request = HttpRequest(
                method = Method.Put,
                target = AwsExamples.pathStyle("chunkObject.txt"),
                headers = mapOf(
                    "x-amz-storage-class" to "REDUCED_REDUNDANCY",
                    "Content-Encoding" to "aws-chunked",
                    "x-amz-decoded-content-length" to DECODED.toString(),
                    "Content-Length" to ENCODED.toString(),
                ),
            )
            val signed = signed(request, Payload.Streaming)
            val chunks = signed.chunks.shouldNotBeNull()
            val first = chunks.chunk(ByteString(ByteArray(CHUNK) { LETTER }))
            val second = chunks.chunk(ByteString(ByteArray(TAIL) { LETTER }))
            val last = chunks.finish()

            signed.signature shouldBe "4f232c4386841ef735655705268965c44a0e4690baa4adea153f7db9fa80a0a9"
            first.head() shouldBe
                "10000;chunk-signature=ad80c730a21e5b8d04586a2213dd63b9a0e99e0e2307b0ade35a65485a288648"
            second.head() shouldBe
                "400;chunk-signature=0055627c9e194cb4542bae2aa5492e3c1575bbb81b612b7d234b86a503ef5497"
            last.head() shouldBe
                "0;chunk-signature=b6c6ea8a5354eaf15b3cb7646744f4275b71ea724fed81ceb9323e279d449df9"
            (first.size + second.size + last.size).toLong() shouldBe ENCODED
            ChunkedLength.signed(DECODED, CHUNK) shouldBe ENCODED
            shouldThrow<IllegalStateException> { chunks.chunk(ByteString(LETTER)) }
            shouldThrow<IllegalArgumentException> { signed(request, Payload.Streaming).chunks?.chunk(ByteString()) }
        }
    }

    context("session credentials") {
        test("are carried as a security token") {
            val credentials = AwsExamples.credentialsOf(session = SESSION)
            val request = HttpRequest(Method.Get, AwsExamples.virtual(OBJECT), headers = mapOf("X-Extra" to "1"))
            val signed = signer.sign(request = request, credentials = credentials, at = AwsExamples.moment)
            val presigned = signer.presign(
                request = request,
                credentials = credentials,
                at = AwsExamples.moment,
                expiresIn = 1.seconds,
            )

            signed.request.headers["x-amz-security-token"] shouldBe SESSION
            signed.request.headers["authorization"].shouldNotBeNull() shouldContain "x-amz-security-token"
            presigned.url shouldContain "X-Amz-Security-Token=$SESSION"
            presigned.url shouldContain "X-Amz-SignedHeaders=host%3Bx-extra"
            presigned.headers shouldBe mapOf("x-extra" to "1")
        }
    }

    context("a signer") {
        test("refuses a presigning lifetime outside one second to seven days") {
            val request = HttpRequest(Method.Get, AwsExamples.virtual(OBJECT))

            shouldThrow<IllegalArgumentException> { presigned(request, 8.days) }
            shouldThrow<IllegalArgumentException> { presigned(request, 0.seconds) }
        }

        test("names its scope and needs a service without whitespace") {
            signer.toString() shouldContain "us-east-1"
            SigV4(Region.UsEast1, "s3express").service shouldBe "s3express"
            shouldThrow<IllegalArgumentException> { SigV4(Region.UsEast1, " ") }
            shouldThrow<IllegalArgumentException> { SigV4(Region.UsEast1, "s 3") }
        }

        test("derives the key of secrets shorter than the shortest key of krypt as HMAC does") {
            val key = SigningKeys.of(
                secret = SecretText.of("minioadmin"),
                date = "20130524",
                region = "us-east-1",
                service = "s3",
            )

            key.reveal { bytes -> Hex.encode(bytes) } shouldBe SHORT_DERIVED_KEY
        }
    }
})

private const val SHORT_DERIVED_KEY: String = "e2b4f57d0d144caa42b017bfbf23204261d86b2819c032a4c2af2bbf20ad27da"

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
import com.davils.k3.auth.request.HttpRequest
import com.davils.k3.auth.request.Method
import com.davils.k3.auth.signing.internal.CanonicalRequest
import com.davils.k3.auth.signing.internal.Primitives
import com.davils.k3.auth.signing.internal.SigV4aKeys
import com.davils.kore.core.outcome.getOrNull
import com.davils.krypt.core.SecretBytes
import com.davils.krypt.core.algorithm.SignatureAlgorithm
import com.davils.krypt.core.encoding.Hex
import com.davils.krypt.primitive.Crypto
import com.davils.krypt.primitive.Verification
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import io.kotest.matchers.string.shouldContain
import io.kotest.matchers.string.shouldStartWith
import kotlinx.io.bytestring.ByteString
import kotlinx.io.bytestring.encodeToByteString
import java.math.BigInteger

private const val ACCESS_KEY: String = "AKISORANDOMAASORANDOM"
private const val VECTOR_KEY: String = "q+jcrXGc+0zWN6uzclKVhvMmUsIfRPa4rlRandom"
private const val PRIVATE: String = "7fd3bd010c0d9c292141c2b77bfbde1042c92e6836fff749d1269ec890fca1bd"
private const val PUBLIC_X: String = "15d242ceebf8d8169fd6a8b5a746c41140414c3b07579038da06af89190fffcb"
private const val PUBLIC_Y: String = "0515242cedd82e94799482e4c0514b505afccf2c0c98d6a553bf539f424c5ec0"
private const val P256_BITS: Int = 256
private const val P256_PREFIX: String = "3059301306072a8648ce3d020106082a8648ce3d03010703420004"

private val vector = AwsExamples.credentialsOf(accessKeyId = ACCESS_KEY, secret = VECTOR_KEY)

private fun bytesOf(hex: String): ByteString {
    val decoded = Hex.decode(hex)
    return decoded.getOrNull().shouldNotBeNull()
}

class SigV4aTest : FunSpec({
    context("the key of signature version 4A") {
        test("is derived as the test vector of the AWS common runtime shows") {
            val scalar = SigV4aKeys.scalarOf(vector)

            scalar.reveal { bytes -> Hex.encode(bytes) } shouldBe PRIVATE
        }

        test("tries the next counter when a candidate is not below the order") {
            val first = SigV4aKeys.scalarOf(vector)
            val candidate = first.reveal { bytes -> BigInteger(1, bytes) }.subtract(BigInteger.ONE)
            val next = SigV4aKeys.scalarOf(vector, limit = candidate.subtract(BigInteger.ONE))

            next.reveal { bytes -> Hex.encode(bytes) } shouldNotBe PRIVATE
            shouldThrow<IllegalStateException> { SigV4aKeys.scalarOf(vector, limit = BigInteger.ZERO) }
            SigV4aKeys.limit.bitLength() shouldBe P256_BITS
        }

        test("is refused by krypt when it is no private key") {
            shouldThrow<IllegalStateException> { Primitives.privateKey(SecretBytes.adopt(ByteArray(P256_BITS))) }
        }
    }

    context("signing") {
        test("writes a signature that the public key of the vector verifies") {
            val request = HttpRequest(Method.Get, AwsExamples.virtual("test.txt"))
            val signed = SigV4a(listOf("us-east-1", "eu-west-1")).sign(request, vector, AwsExamples.moment)
            val canonical = CanonicalRequest(signed.request, Payload.Unsigned.hash)
            val text = listOf(
                "AWS4-ECDSA-P256-SHA256",
                "20130524T000000Z",
                "20130524/s3/aws4_request",
                Primitives.sha256Hex(canonical.text),
            ).joinToString("\n")
            val crypto = Crypto()
            val decoded = crypto.keys.decodePublic(bytesOf(P256_PREFIX + PUBLIC_X + PUBLIC_Y))
            val publicKey = decoded.getOrNull().shouldNotBeNull()
            val signature = bytesOf(signed.signature)

            signed.request.headers["x-amz-region-set"] shouldBe "us-east-1,eu-west-1"
            signed.request.headers["authorization"].shouldNotBeNull() shouldStartWith
                "AWS4-ECDSA-P256-SHA256 Credential=AKISORANDOMAASORANDOM/20130524/s3/aws4_request"
            crypto.signatures.verify(
                key = publicKey,
                data = text.encodeToByteString(),
                signature = signature,
                algorithm = SignatureAlgorithm.EcdsaSha256,
            ) shouldBe Verification.Valid
            signed.chunks shouldBe null
        }

        test("signs for every region by default and needs a region set and a service") {
            SigV4a().toString() shouldContain "[*]"
            SigV4a().regionSet shouldBe listOf("*")
            SigV4a(service = "s3-object-lambda").service shouldBe "s3-object-lambda"
            shouldThrow<IllegalArgumentException> { SigV4a(emptyList()) }
            shouldThrow<IllegalArgumentException> { SigV4a(listOf(" ")) }
            shouldThrow<IllegalArgumentException> { SigV4a(service = "s 3") }
            shouldThrow<IllegalArgumentException> { SigV4a(service = "") }
        }
    }
})

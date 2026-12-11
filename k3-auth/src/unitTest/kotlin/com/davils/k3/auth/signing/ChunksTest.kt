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
import com.davils.k3.core.checksum.ChecksumAlgorithm
import com.davils.k3.core.checksum.checksum
import com.davils.k3.core.model.Region
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import io.kotest.matchers.string.shouldContain
import kotlinx.io.bytestring.ByteString

private const val CRLF: String = "\r\n"
private const val SIZE: Int = 1_000
private const val CHUNK: Int = 300
private const val HEX: Int = 64
private const val LETTER: Byte = 'b'.code.toByte()

private val body = ByteString(ByteArray(SIZE) { LETTER })

private fun pieces(): List<ByteString> = (0 until SIZE step CHUNK).map { start ->
    ByteString(body.toByteArray().copyOfRange(fromIndex = start, toIndex = minOf(a = start + CHUNK, b = SIZE)))
}

private suspend fun signedWith(payload: Payload): SignedRequest {
    val request = HttpRequest(Method.Put, AwsExamples.virtual("object"))
    return SigV4(Region.UsEast1).sign(
        request = request,
        credentials = AwsExamples.credentials,
        at = AwsExamples.moment,
        payload = payload,
    )
}

class ChunksTest : FunSpec({
    context("signed chunks with a trailing checksum") {
        test("end with the checksum and its signature and match their announced length") {
            val chunks = signedWith(Payload.StreamingWithTrailer).chunks.shouldNotBeNull()
            val checksum = ChecksumAlgorithm.Crc32c.checksum(body)
            val encoded = pieces().map { piece -> chunks.chunk(piece) } + chunks.finish(checksum)
            val last = encoded.last().text()

            last shouldContain "x-amz-checksum-crc32c:${checksum.value}\r\nx-amz-trailer-signature:"
            encoded.sumOf { piece -> piece.size }.toLong() shouldBe
                ChunkedLength.signed(SIZE.toLong(), CHUNK, ChecksumAlgorithm.Crc32c)
            chunks.toString() shouldContain "us-east-1"
        }
    }

    context("unsigned chunks") {
        test("frame their data and match their announced length with and without a trailer") {
            val checksum = ChecksumAlgorithm.Sha256.checksum(body)
            val plain = pieces().map(UnsignedChunks::chunk) + UnsignedChunks.finish()
            val trailed = pieces().map(UnsignedChunks::chunk) + UnsignedChunks.finish(checksum)
            val trailer = "${checksum.algorithm.header}:${checksum.value}"

            plain.first().text() shouldContain "12c\r\n"
            plain.last().text() shouldBe "0\r\n\r\n"
            trailed.last().text() shouldBe "0$CRLF$trailer$CRLF$CRLF"
            plain.sumOf { piece -> piece.size }.toLong() shouldBe ChunkedLength.unsigned(SIZE.toLong(), CHUNK)
            trailed.sumOf { piece -> piece.size }.toLong() shouldBe
                ChunkedLength.unsigned(SIZE.toLong(), CHUNK, ChecksumAlgorithm.Sha256)
            shouldThrow<IllegalArgumentException> { UnsignedChunks.chunk(ByteString()) }
        }

        test("of an empty body are the last chunk alone") {
            ChunkedLength.unsigned(0, CHUNK) shouldBe UnsignedChunks.finish().size.toLong()
            shouldThrow<IllegalArgumentException> { ChunkedLength.unsigned(-1, CHUNK) }
            shouldThrow<IllegalArgumentException> { ChunkedLength.signed(1, 0) }
        }
    }

    context("payloads") {
        test("name the hash they put into the signature") {
            Payload.Unsigned.hash shouldBe "UNSIGNED-PAYLOAD"
            Payload.Streaming.hash shouldBe "STREAMING-AWS4-HMAC-SHA256-PAYLOAD"
            Payload.UnsignedWithTrailer.hash shouldBe "STREAMING-UNSIGNED-PAYLOAD-TRAILER"
            Payload.StreamingWithTrailer.hash shouldBe "STREAMING-AWS4-HMAC-SHA256-PAYLOAD-TRAILER"
            Payload.Hashed.Empty.hash shouldBe "e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855"
        }

        test("read a hash only as 64 lower case hex digits and compare by it") {
            val hash = Payload.Hashed.Empty.hash

            Payload.Hashed.parseOrNull(hash) shouldBe Payload.Hashed.Empty
            Payload.Hashed.parseOrNull(hash)?.hashCode() shouldBe Payload.Hashed.Empty.hashCode()
            Payload.Hashed.parseOrNull("ABC") shouldBe null
            Payload.Hashed.parseOrNull("Z".repeat(HEX)) shouldBe null
            Payload.Hashed.parseOrNull(hash.uppercase()) shouldBe null
            Payload.Hashed.Empty shouldNotBe Payload.Unsigned
            Payload.Hashed.Empty.toString() shouldContain hash
        }

        test("leave an unsigned upload without a chunk signer") {
            signedWith(Payload.UnsignedWithTrailer).chunks shouldBe null
            signedWith(Payload.Streaming).toString() shouldContain "chunked=true"
        }
    }
})

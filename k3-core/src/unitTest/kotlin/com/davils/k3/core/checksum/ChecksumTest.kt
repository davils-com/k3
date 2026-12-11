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

package com.davils.k3.core.checksum

import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.kotest.property.Arb
import io.kotest.property.arbitrary.byte
import io.kotest.property.arbitrary.byteArray
import io.kotest.property.arbitrary.int
import io.kotest.property.arbitrary.of
import io.kotest.property.checkAll
import kotlinx.io.bytestring.ByteString
import kotlinx.io.bytestring.encodeToByteString
import kotlin.io.encoding.Base64

private val check: ByteString = "123456789".encodeToByteString()

private const val MAX_BYTES: Int = 512
private const val PARTS: Int = 3

class ChecksumTest : FunSpec({
    context("an algorithm") {
        test("computes the check values of its specification") {
            ChecksumAlgorithm.Crc32.checksum(check).value shouldBe "y/Q5Jg=="
            ChecksumAlgorithm.Crc32c.checksum(check).value shouldBe "4waSgw=="
            ChecksumAlgorithm.Crc64Nvme.checksum(check).value shouldBe "rosUhgp5mIg="
            ChecksumAlgorithm.Sha1.checksum("abc".encodeToByteString()).value shouldBe "qZk+NkcGgWq6PiVxeFDCbJzQ2J0="
            ChecksumAlgorithm.Sha256.checksum("abc".encodeToByteString()).value shouldBe
                "ungWv48Bz+pBQUDeXa4iI7ADYaOWF3qctBD/YfIAFa0="
        }

        test("names its header and is found by its name") {
            ChecksumAlgorithm.Crc32c.header shouldBe "x-amz-checksum-crc32c"
            ChecksumAlgorithm.ofWireNameOrNull("crc64nvme") shouldBe ChecksumAlgorithm.Crc64Nvme
            ChecksumAlgorithm.ofWireNameOrNull("MD5") shouldBe null
            ChecksumType.ofWireNameOrNull("full_object") shouldBe ChecksumType.FullObject
            ChecksumType.ofWireNameOrNull("PARTIAL") shouldBe null
            ChecksumType.Composite.wireName shouldBe "COMPOSITE"
        }

        test("is the same over any split of the bytes") {
            checkAll(
                Arb.of(ChecksumAlgorithm.entries),
                Arb.byteArray(Arb.int(0..MAX_BYTES), Arb.byte()),
                Arb.int(0..MAX_BYTES),
            ) {
                    algorithm,
                    bytes,
                    cut,
                ->
                val at = cut.coerceAtMost(bytes.size)
                val split = Checksummer.of(algorithm)
                split.update(bytes, offset = 0, length = at)
                split.update(bytes, offset = at)
                split.finish() shouldBe algorithm.checksum(ByteString(bytes))
            }
        }
    }

    context("a checksummer") {
        test("is finished once and checks its range") {
            val checksummer = Checksummer.of(ChecksumAlgorithm.Crc32)
            checksummer.toString() shouldBe "Checksummer(CRC32)"
            shouldThrow<IndexOutOfBoundsException> { checksummer.update(ByteArray(2), offset = 1, length = 2) }
            shouldThrow<IndexOutOfBoundsException> { checksummer.update(ByteArray(2), offset = -1, length = 1) }
            shouldThrow<IndexOutOfBoundsException> { checksummer.update(ByteArray(2), offset = 0, length = -1) }
            checksummer.finish()
            shouldThrow<IllegalStateException> { checksummer.finish() }
            shouldThrow<IllegalStateException> { checksummer.update(ByteString()) }
        }
    }

    context("a checksum") {
        test("is read as S3 writes it") {
            val full = Checksum.parseOrNull(ChecksumAlgorithm.Crc32c, "4waSgw==")
            full?.isFullObject shouldBe true
            full?.parts shouldBe null
            full?.toString() shouldBe "CRC32C:4waSgw=="
            Checksum.parseOrNull(ChecksumAlgorithm.Crc32c, "4waSgw==-$PARTS")?.parts shouldBe PARTS
            listOf("", "4waSgw", "AAAAAAAA", "4waSgw==-0", "4waSgw==-x", "4waSgw==-").forEach { text ->
                Checksum.parseOrNull(ChecksumAlgorithm.Crc32c, text) shouldBe null
            }
        }

        test("has the length of its algorithm") {
            shouldThrow<IllegalArgumentException> { Checksum.of(ChecksumAlgorithm.Crc32, ByteString(1)) }
        }

        test("equals a checksum of the same algorithm and value") {
            val first = ChecksumAlgorithm.Crc32.checksum(check)
            val second = ChecksumAlgorithm.Crc32.checksum(check)
            (first == second) shouldBe true
            first.hashCode() shouldBe second.hashCode()
            (first == ChecksumAlgorithm.Crc32c.checksum(check)) shouldBe false
            first.equals("y/Q5Jg==") shouldBe false
        }
    }

    context("a composite checksum") {
        test("is the checksum of the part checksums with their count") {
            val parts = listOf("a", "b").map { text -> ChecksumAlgorithm.Crc32.checksum(text.encodeToByteString()) }
            val joined = parts.fold(ByteArray(0)) { bytes, part ->
                bytes + Base64.decode(part.value)
            }
            val expected = ChecksumAlgorithm.Crc32.checksum(ByteString(joined)).value
            compositeChecksum(ChecksumAlgorithm.Crc32, parts).value shouldBe "$expected-2"
        }

        test("refuses empty, foreign or composite parts") {
            val crc = ChecksumAlgorithm.Crc32.checksum(check)
            val composite = compositeChecksum(ChecksumAlgorithm.Crc32, listOf(crc))
            shouldThrow<IllegalArgumentException> { compositeChecksum(ChecksumAlgorithm.Crc32, emptyList()) }
            shouldThrow<IllegalArgumentException> { compositeChecksum(ChecksumAlgorithm.Crc32c, listOf(crc)) }
            shouldThrow<IllegalArgumentException> { compositeChecksum(ChecksumAlgorithm.Crc32, listOf(composite)) }
        }
    }

    context("the Content-MD5 header") {
        test("is the Base64 of the MD5 of the body") {
            ContentMd5.HEADER shouldBe "Content-MD5"
            ContentMd5.of(ByteString()) shouldBe "1B2M2Y8AsgTpgAmY7PhCfg=="
            ContentMd5.of("abc".encodeToByteString()) shouldBe "kAFQmDzST7DWlj99KOF/cg=="
        }
    }
})

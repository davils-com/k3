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

@file:OptIn(DavilsInternal::class)

package com.davils.k3.core.encryption

import com.davils.kore.core.annotation.DavilsInternal
import com.davils.kore.core.text.SafeText
import com.davils.krypt.core.SecretBytes
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import io.kotest.matchers.string.shouldContain

private const val KEY_BYTES: Int = 32
private const val LONGEST_KEY_ID: Int = 2_048
private const val KEY_ID: String = "alias/logs"
private val context: Map<String, String> = mapOf("app" to "k3")

private fun customerKey(size: Int): Encryption.CustomerKey? = Encryption.CustomerKey.ofOrNull(
    SecretBytes.copyOf(ByteArray(size)),
)

class EncryptionTest : FunSpec({
    context("a customer key") {
        test("carries the MD5 of the key and hides the key") {
            val key = customerKey(KEY_BYTES).shouldNotBeNull()
            key.keyMd5 shouldBe "cLyPS3KoaSFGi/joRB3OUQ=="
            key.toString() shouldContain SafeText.REDACTED
            key shouldBe customerKey(KEY_BYTES)
            key.hashCode() shouldBe key.keyMd5.hashCode()
        }

        test("survives the destruction of the caller's copy") {
            val original = SecretBytes.copyOf(ByteArray(KEY_BYTES) { index -> index.toByte() })
            val key = Encryption.CustomerKey.ofOrNull(original).shouldNotBeNull()
            original.destroy()
            key.key.isDestroyed shouldBe false
            Encryption.CustomerKey.ofOrNull(original) shouldBe null
        }

        test("is 32 bytes long") {
            customerKey(KEY_BYTES - 1) shouldBe null
            customerKey(KEY_BYTES + 1) shouldBe null
        }
    }

    context("KMS encryption") {
        test("is equal by key, context and bucket key") {
            val kms = Encryption.Kms.ofOrNull(keyId = KEY_ID, context = context, isBucketKeyEnabled = true)
            val same = Encryption.Kms.ofOrNull(keyId = KEY_ID, context = context, isBucketKeyEnabled = true)
            val other = Encryption.Kms.ofOrNull(keyId = KEY_ID, context = context, isBucketKeyEnabled = false)
            kms shouldBe same
            kms.hashCode() shouldBe same.hashCode()
            kms shouldNotBe other
            kms.shouldNotBeNull().toString() shouldBe "Kms(alias/logs, [app])"
            val default = Encryption.Kms.ofOrNull().shouldNotBeNull()
            default.toString() shouldBe "Kms(aws/s3, [])"
            val longest = Encryption.Kms.ofOrNull(keyId = "a".repeat(LONGEST_KEY_ID)).shouldNotBeNull()
            longest.keyId?.length shouldBe LONGEST_KEY_ID
        }

        test("refuses blank, overlong or controlled key ids and contexts") {
            listOf("", " ", "a".repeat(LONGEST_KEY_ID + 1), "key\n").forEach { keyId ->
                Encryption.Kms.ofOrNull(keyId = keyId) shouldBe null
                Encryption.DualLayerKms.ofOrNull(keyId = keyId) shouldBe null
            }
            Encryption.Kms.ofOrNull(context = mapOf("a\u0000" to "b")) shouldBe null
            Encryption.Kms.ofOrNull(context = mapOf("a" to "b\r")) shouldBe null
        }

        test("in two layers is equal by key and context") {
            val dual = Encryption.DualLayerKms.ofOrNull(keyId = KEY_ID, context = context)
            val same = Encryption.DualLayerKms.ofOrNull(keyId = KEY_ID, context = context)
            dual shouldBe same
            dual.hashCode() shouldBe same.hashCode()
            dual shouldNotBe Encryption.DualLayerKms.ofOrNull(keyId = KEY_ID)
            val default = Encryption.DualLayerKms.ofOrNull().shouldNotBeNull()
            default.toString() shouldBe "DualLayerKms(aws/s3, [])"
            Encryption.S3Managed.toString() shouldBe "S3Managed"
        }
    }
})

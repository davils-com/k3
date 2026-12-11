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

package com.davils.k3.core

import com.davils.k3.core.encryption.Encryption
import com.davils.k3.core.endpoint.Endpoint
import com.davils.k3.core.failure.ErrorCode
import com.davils.k3.core.failure.Failure
import com.davils.k3.core.model.BucketName
import com.davils.k3.core.model.Metadata
import com.davils.k3.core.model.Region
import com.davils.krypt.core.SecretBytes
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe

private const val NOT_FOUND: Int = 404
private const val METHOD_NOT_ALLOWED: Int = 405
private const val NOT_IMPLEMENTED: Int = 501
private const val KEY_BYTES: Int = 32
private const val KEY_ID: String = "key"
private const val OTHER: String = "other"
private const val STORAGE: String = "https://storage.example"

private fun service(
    status: Int = NOT_FOUND,
    code: ErrorCode = ErrorCode.NoSuchKey,
    detail: String = KEY_ID,
    requestId: String = KEY_ID,
    extendedRequestId: String = KEY_ID,
    region: Region = Region.EuWest1,
): Failure.Service = Failure.Service(
    status = status,
    code = code,
    detail = detail,
    requestId = requestId,
    extendedRequestId = extendedRequestId,
    region = region,
)

class EqualityTest : FunSpec({
    test("a service failure differs in every part it carries") {
        val base = service()
        val variants = listOf(
            service(status = NOT_IMPLEMENTED),
            service(code = ErrorCode.NoSuchBucket),
            service(detail = OTHER),
            service(requestId = OTHER),
            service(extendedRequestId = OTHER),
            service(region = Region.UsEast1),
        )
        variants.forEach { variant -> variant shouldNotBe base }
        base shouldNotBe Failure.Closed
        base.isUnsupported shouldBe false
        Failure.Service(status = METHOD_NOT_ALLOWED, code = ErrorCode.Unknown).isUnsupported shouldBe true
        Failure.Service(status = NOT_FOUND, code = ErrorCode.NotImplemented).isUnsupported shouldBe true
        Failure.Service(status = NOT_IMPLEMENTED, code = ErrorCode.Unknown).isUnsupported shouldBe true
    }

    test("encryption settings differ from other kinds and in every part") {
        val kms = Encryption.Kms.ofOrNull(keyId = KEY_ID).shouldNotBeNull()
        val dual = Encryption.DualLayerKms.ofOrNull(keyId = KEY_ID).shouldNotBeNull()
        val customer = Encryption.CustomerKey.ofOrNull(SecretBytes.copyOf(ByteArray(KEY_BYTES))).shouldNotBeNull()
        listOf<Any>(kms, dual, customer, Encryption.S3Managed).forEach { left ->
            listOf<Any>(kms, dual, customer, Encryption.S3Managed).forEach { right ->
                (left == right) shouldBe (left === right)
            }
        }
        kms shouldNotBe Encryption.Kms.ofOrNull(keyId = OTHER)
        kms shouldNotBe Encryption.Kms.ofOrNull(keyId = KEY_ID, context = mapOf(KEY_ID to OTHER))
        dual shouldNotBe Encryption.DualLayerKms.ofOrNull(keyId = OTHER)
        dual shouldNotBe Encryption.DualLayerKms.ofOrNull(keyId = KEY_ID, context = mapOf(KEY_ID to OTHER))
    }

    test("endpoints and targets differ from other kinds and in every part") {
        val endpoint = Endpoint.parse(STORAGE)
        val target = endpoint.target(BucketName.parse(KEY_ID))
        endpoint shouldNotBe STORAGE
        target shouldNotBe endpoint
        target shouldNotBe Endpoint.parse("http://storage.example").target(BucketName.parse(KEY_ID))
        target shouldNotBe Endpoint.parse("$STORAGE:8443").target(BucketName.parse(KEY_ID))
        target shouldNotBe endpoint.target(BucketName.parse(OTHER))
    }

    test("metadata keys are tokens of letters, digits and symbols") {
        Metadata.ofOrNull(mapOf("Az09!#$%&'*+.^_`|~-" to KEY_ID)).shouldNotBeNull()
        val refused = listOf("ä", "@", "[", "{", "/", "\u007f")
        refused.forEach { key -> Metadata.ofOrNull(mapOf(key to KEY_ID)) shouldBe null }
    }
})

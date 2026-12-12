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

package com.davils.k3.client.internal.directory

import com.davils.k3.auth.request.Method
import com.davils.k3.client.bucket.Session
import com.davils.k3.client.fixture.credentials
import com.davils.k3.client.internal.execution.Request
import com.davils.k3.client.internal.execution.Safety
import com.davils.k3.core.failure.Failure
import com.davils.k3.core.model.BucketName
import com.davils.kore.core.outcome.Outcome
import com.davils.krypt.core.SecretText
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import kotlin.time.Instant

private const val BUCKETS: Int = 257
private const val SESSION_HEADER: String = "x-amz-s3session-token"

private val now = Instant.parse("2026-12-01T00:00:00Z")
private val later = Instant.parse("2026-12-02T00:00:00Z")

private fun directoryOf(index: Int): BucketName = BucketName.parse("b$index--use1-az1--x-s3")

private fun requestTo(bucket: BucketName?): Request =
    Request(operation = "GetObject", method = Method.Get, safety = Safety.ReadOnly, bucket = bucket)

private fun sessionOf(accessKeyId: String = "ASIAS"): Session = Session(
    accessKeyId = accessKeyId,
    secretAccessKey = SecretText.of("secret"),
    token = SecretText.of("token"),
    expiration = later,
)

class SessionsTest : FunSpec({
    test("evicts the oldest session once 256 are cached") {
        val created = mutableListOf<BucketName>()
        val sessions = Sessions(now = { now }, create = { bucket ->
            created += bucket
            Outcome.Success(sessionOf())
        })
        for (index in 0 until BUCKETS) {
            sessions.signing(requestTo(directoryOf(index)), credentials())
        }
        sessions.signing(requestTo(directoryOf(BUCKETS - 1)), credentials())
        created.size shouldBe BUCKETS
        sessions.signing(requestTo(directoryOf(0)), credentials())
        created.size shouldBe BUCKETS + 1
    }

    test("passes requests without a directory bucket through and refuses unusable sessions") {
        val sessions = Sessions(now = { now }, create = { Outcome.Success(sessionOf(accessKeyId = " ")) })
        val passed = sessions.signing(requestTo(null), credentials())
        val plain = passed.shouldBeInstanceOf<Outcome.Success<SessionSigned>>()
        plain.value.request.headers[SESSION_HEADER] shouldBe null
        sessions.presignable(plain.value) shouldBe plain.value
        val refused = sessions.signing(requestTo(directoryOf(1)), credentials())
        refused.shouldBeInstanceOf<Outcome.Failure<Failure>>().failure.shouldBeInstanceOf<Failure.Credentials>()
    }
})

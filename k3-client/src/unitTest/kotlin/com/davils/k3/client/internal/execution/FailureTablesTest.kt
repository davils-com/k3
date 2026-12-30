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

package com.davils.k3.client.internal.execution

import com.davils.k3.auth.request.Method
import com.davils.k3.client.client
import com.davils.k3.core.checksum.ChecksumAlgorithm
import com.davils.k3.core.failure.ErrorCode
import com.davils.k3.core.failure.Failure
import com.davils.k3.core.failure.FailureClass
import com.davils.kapi.runtime.client.call.CallFailure
import com.davils.kapi.runtime.core.destination.DestinationRefusal
import com.davils.kapi.runtime.core.framing.FramingFailure
import com.davils.kore.core.validation.report.ValidationException
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import kotlinx.coroutines.flow.emptyFlow

private const val SATURATED: String = "saturated"
private const val CONNECT: String = "ConnectException"

private const val LIMIT: Long = 5

private fun service(code: ErrorCode, status: Int): Failure = Failure.Service(status = status, code = code, detail = "")

private fun request(safety: Safety, content: Content = Content.Empty): Request =
    Request(operation = "Test", method = Method.Put, safety = safety, content = content)

private fun quiet(): List<Failure> {
    val report = shouldThrow<ValidationException> { client { } }.report
    return listOf(
        Failure.Tls("handshake"),
        Failure.ChecksumMismatch(ChecksumAlgorithm.Crc32, expected = "a", actual = "b"),
        Failure.Credentials("none"),
        Failure.Rejected(SATURATED),
        Failure.Refused("no"),
        Failure.Malformed("bad"),
        Failure.TooLarge(1),
        Failure.Invalid(report),
        Failure.Storage("disk"),
        Failure.Closed,
    )
}

class FailureTablesTest : FunSpec({
    context("the retry policy") {
        val throttled = service(ErrorCode.SlowDown, 503)
        val internal = service(ErrorCode.InternalError, 500)
        val denied = service(ErrorCode.AccessDenied, 403)
        val unsent = Failure.Transport(reason = CONNECT, isSent = false)
        val uncertain = Failure.Transport(reason = "reset", isSent = true)

        test("retries a read after every transient or uncertain failure") {
            val retries = RetryPolicy(isUncertainRetried = false).retried(request(Safety.ReadOnly))
            listOf(throttled, internal, unsent, uncertain).all(retries::isRetryable) shouldBe true
            retries.isRetryable(denied) shouldBe false
        }

        test("retries an idempotent write after an uncertain failure only when allowed") {
            val strict = RetryPolicy(isUncertainRetried = false).retried(request(Safety.Idempotent))
            val lenient = RetryPolicy(isUncertainRetried = true).retried(request(Safety.Idempotent))
            strict.isRetryable(uncertain) shouldBe false
            strict.isRetryable(internal) shouldBe true
            lenient.isRetryable(uncertain) shouldBe true
        }

        test("retries an unsafe call only when it provably had no effect") {
            val retries = RetryPolicy(isUncertainRetried = true).retried(request(Safety.Unsafe))
            retries.isRetryable(unsent) shouldBe true
            retries.isRetryable(throttled) shouldBe true
            retries.isRetryable(internal) shouldBe false
            retries.isRetryable(uncertain) shouldBe false
            quiet().none(retries::isRetryable) shouldBe true
        }

        test("never retries a streamed body") {
            val stream = Content.Stream(
                length = 1,
                mediaType = null,
                checksum = ChecksumAlgorithm.Crc32c,
            ) { emptyFlow() }
            val retries = RetryPolicy(isUncertainRetried = true).retried(request(Safety.ReadOnly, stream))
            retries shouldBe Retries.None
            Retries.None.isRetryable(unsent) shouldBe false
        }

        test("never retries a failure that is not of the transport or the service") {
            val classes = FailureClass.entries.toSet()
            quiet().none { failure -> RetryPolicy.isRetryable(failure, classes) } shouldBe true
        }

        test("counts only faults of the server or the network against the breaker") {
            RetryPolicy.isServerFault(unsent) shouldBe true
            RetryPolicy.isServerFault(Failure.Tls("x")) shouldBe true
            RetryPolicy.isServerFault(internal) shouldBe true
            RetryPolicy.isServerFault(denied) shouldBe false
            val local = quiet().drop(1)
            local.none(RetryPolicy::isServerFault) shouldBe true
        }
    }

    context("the faults of the transport") {
        test("tell a TLS failure and an unsent call from one that may have been sent") {
            Faults.of(CallFailure.Unreachable("SSLHandshakeException")).shouldBeInstanceOf<Failure.Tls>()
            Faults.of(CallFailure.Unreachable(CONNECT)) shouldBe
                Failure.Transport(reason = CONNECT, isSent = false)
            Faults.of(
                CallFailure.Unreachable("IOException"),
            ) shouldBe Failure.Transport(reason = "IOException", isSent = true)
            Faults.of(CallFailure.TimedOut).shouldBeInstanceOf<Failure.Transport>().isTimeout shouldBe true
        }

        test("map an answer in a content coding that cannot be decoded to a malformed answer") {
            val failure = Faults.of(CallFailure.Encoding(coding = "gzip", reason = "Corrupt"))

            failure.shouldBeInstanceOf<Failure.Malformed>()
            RetryPolicy.isRetryable(failure, FailureClass.entries.toSet()) shouldBe false
        }

        test("map limits, refusals and rejections") {
            Faults.of(CallFailure.TooLarge(LIMIT)) shouldBe Failure.TooLarge(LIMIT)
            Faults.of(CallFailure.Rejected(SATURATED)) shouldBe Failure.Rejected(SATURATED)
            val destination = CallFailure.DestinationRefused(DestinationRefusal.entries.first())
            Faults.of(destination).shouldBeInstanceOf<Failure.Refused>()
            val refused = listOf(
                CallFailure.ParameterRefused("p"),
                CallFailure.PathRefused("p"),
                CallFailure.Unsent("i"),
                CallFailure.Aborted("i"),
                CallFailure.CredentialMissing,
                CallFailure.CredentialMalformed("s"),
                CallFailure.BaseUrlMissing,
                CallFailure.TooManyRedirects(1),
                CallFailure.CrossOrigin,
                CallFailure.Framing(FramingFailure.entries.first()),
                CallFailure.ChannelsNotInstalled,
                CallFailure.ChannelFramesUnbounded(1),
                CallFailure.ChannelQueuesUnbounded,
                CallFailure.ChannelSettingRefused("extensions"),
                CallFailure.HandshakeRefused(400),
            )
            refused.map { failure -> Faults.of(failure)::class }.toSet() shouldBe setOf(Failure.Refused::class)
        }
    }
})

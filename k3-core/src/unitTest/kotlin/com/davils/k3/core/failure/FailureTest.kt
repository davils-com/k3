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

package com.davils.k3.core.failure

import com.davils.k3.core.checksum.ChecksumAlgorithm
import com.davils.k3.core.model.Region
import com.davils.kore.core.validation.Validatable
import com.davils.kore.core.validation.ValidationScope
import com.davils.kore.core.validation.report.ValidationReport
import com.davils.kore.core.validation.validate
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import io.kotest.matchers.string.shouldNotContain

private val empty: ValidationReport = object : Validatable {
    override fun ValidationScope.validate() = Unit
}.validate("input")

private const val DETAIL: String = "gone\u0007"
private const val TOO_LONG: Int = 257

class FailureTest : FunSpec({
    context("an error of S3") {
        test("is classified by its status and code") {
            Failure.Service(status = 503, code = ErrorCode.SlowDown).classification shouldBe FailureClass.Transient
            Failure.Service(status = 500, code = ErrorCode.Unknown).classification shouldBe FailureClass.Transient
            Failure.Service(status = 404, code = ErrorCode.NoSuchKey).classification shouldBe FailureClass.Permanent
        }

        test("names what kind of error it is") {
            Failure.Service(status = 404, code = ErrorCode.NoSuchKey).isNotFound shouldBe true
            Failure.Service(status = 403, code = ErrorCode.AccessDenied).isForbidden shouldBe true
            Failure.Service(status = 409, code = ErrorCode.BucketNotEmpty).isConflict shouldBe true
            Failure.Service(status = 412, code = ErrorCode.PreconditionFailed).isPreconditionFailed shouldBe true
            Failure.Service(status = 304, code = ErrorCode.NotModified).isPreconditionFailed shouldBe true
            Failure.Service(status = 409, code = ErrorCode.ConditionalRequestConflict).isPreconditionFailed shouldBe
                true
            Failure.Service(status = 400, code = ErrorCode.Unknown).isPreconditionFailed shouldBe false
            Failure.Service(status = 416, code = ErrorCode.InvalidRange).isRangeNotSatisfiable shouldBe true
            Failure.Service(status = 501, code = ErrorCode.Unknown).isUnsupported shouldBe true
            Failure.Service(status = 405, code = ErrorCode.MethodNotAllowed).isUnsupported shouldBe true
            Failure.Service(status = 400, code = ErrorCode.NotImplemented).isUnsupported shouldBe true
            Failure.Service(status = 400, code = ErrorCode.InvalidRequest).isUnsupported shouldBe false
            val other = Failure.Service(status = 400, code = ErrorCode.InvalidRequest)
            listOf(other.isNotFound, other.isForbidden, other.isConflict, other.isRangeNotSatisfiable).forEach { flag ->
                flag shouldBe false
            }
        }

        test("shows its message safely and equals an error of the same values") {
            val failure = Failure.Service(
                status = 404,
                code = ErrorCode.NoSuchKey,
                detail = DETAIL,
                requestId = "R",
                extendedRequestId = "X",
                region = Region.EuCentral1,
            )
            failure.message shouldBe "S3 answered 404 NoSuchKey: gone\\u{0007}"
            failure.detail shouldBe "gone\\u{0007}"
            failure.toString() shouldContain "requestId=R"
            Failure.Service(status = 404, code = ErrorCode.NoSuchKey).message shouldBe "S3 answered 404 NoSuchKey"
            val same = Failure.Service(
                status = 404,
                code = ErrorCode.NoSuchKey,
                detail = DETAIL,
                requestId = "R",
                extendedRequestId = "X",
                region = Region.EuCentral1,
            )
            (failure == same) shouldBe true
            failure.hashCode() shouldBe same.hashCode()
            (failure == Failure.Service(status = 404, code = ErrorCode.NoSuchKey)) shouldBe false
            val variants = listOf(
                Failure.Service(status = 400, code = ErrorCode.NoSuchKey),
                Failure.Service(status = 404, code = ErrorCode.NoSuchBucket),
                Failure.Service(status = 404, code = ErrorCode.NoSuchKey, detail = DETAIL),
                Failure.Service(status = 404, code = ErrorCode.NoSuchKey, detail = DETAIL, requestId = "R"),
                Failure.Service(
                    status = 404,
                    code = ErrorCode.NoSuchKey,
                    detail = DETAIL,
                    requestId = "R",
                    extendedRequestId = "X",
                ),
            )
            variants.forEach { variant -> (failure == variant) shouldBe false }
            (failure as Any? == null) shouldBe false
        }
    }

    context("an error code") {
        test("knows throttling, transient and redirect codes") {
            ErrorCode.SlowDown.isThrottling shouldBe true
            ErrorCode.SlowDown.isTransient shouldBe true
            ErrorCode.InternalError.isTransient shouldBe true
            ErrorCode.NoSuchKey.isTransient shouldBe false
            ErrorCode.PermanentRedirect.isRedirect shouldBe true
            ErrorCode.NoSuchKey.isRedirect shouldBe false
            ErrorCode.NoSuchObjectLockConfiguration.value shouldBe "ObjectLockConfigurationNotFoundError"
            ErrorCode.Unknown.toString() shouldBe "Unknown"
        }

        test("names every code as S3 writes it") {
            val named = listOf(
                ErrorCode.AccessDenied to "AccessDenied",
                ErrorCode.AccountProblem to "AccountProblem",
                ErrorCode.AuthorizationHeaderMalformed to "AuthorizationHeaderMalformed",
                ErrorCode.BadDigest to "BadDigest",
                ErrorCode.BucketAlreadyExists to "BucketAlreadyExists",
                ErrorCode.BucketAlreadyOwnedByYou to "BucketAlreadyOwnedByYou",
                ErrorCode.BucketNotEmpty to "BucketNotEmpty",
                ErrorCode.ConditionalRequestConflict to "ConditionalRequestConflict",
                ErrorCode.EntityTooLarge to "EntityTooLarge",
                ErrorCode.EntityTooSmall to "EntityTooSmall",
                ErrorCode.ExpiredToken to "ExpiredToken",
                ErrorCode.IllegalLocationConstraintException to "IllegalLocationConstraintException",
                ErrorCode.InternalError to "InternalError",
                ErrorCode.InvalidAccessKeyId to "InvalidAccessKeyId",
                ErrorCode.InvalidArgument to "InvalidArgument",
                ErrorCode.InvalidBucketName to "InvalidBucketName",
                ErrorCode.InvalidBucketState to "InvalidBucketState",
                ErrorCode.InvalidDigest to "InvalidDigest",
                ErrorCode.InvalidObjectState to "InvalidObjectState",
                ErrorCode.InvalidPart to "InvalidPart",
                ErrorCode.InvalidPartOrder to "InvalidPartOrder",
                ErrorCode.InvalidRange to "InvalidRange",
                ErrorCode.InvalidRequest to "InvalidRequest",
                ErrorCode.InvalidStorageClass to "InvalidStorageClass",
                ErrorCode.InvalidToken to "InvalidToken",
                ErrorCode.KeyTooLongError to "KeyTooLongError",
                ErrorCode.MalformedXML to "MalformedXML",
                ErrorCode.MethodNotAllowed to "MethodNotAllowed",
                ErrorCode.MissingContentLength to "MissingContentLength",
                ErrorCode.NoSuchBucket to "NoSuchBucket",
                ErrorCode.NoSuchBucketPolicy to "NoSuchBucketPolicy",
                ErrorCode.NoSuchCORSConfiguration to "NoSuchCORSConfiguration",
                ErrorCode.NoSuchKey to "NoSuchKey",
                ErrorCode.NoSuchLifecycleConfiguration to "NoSuchLifecycleConfiguration",
                ErrorCode.NoSuchPublicAccessBlockConfiguration to "NoSuchPublicAccessBlockConfiguration",
                ErrorCode.NoSuchTagSet to "NoSuchTagSet",
                ErrorCode.NoSuchUpload to "NoSuchUpload",
                ErrorCode.NoSuchVersion to "NoSuchVersion",
                ErrorCode.NoSuchWebsiteConfiguration to "NoSuchWebsiteConfiguration",
                ErrorCode.NotImplemented to "NotImplemented",
                ErrorCode.NotModified to "NotModified",
                ErrorCode.OperationAborted to "OperationAborted",
                ErrorCode.PermanentRedirect to "PermanentRedirect",
                ErrorCode.PreconditionFailed to "PreconditionFailed",
                ErrorCode.Redirect to "Redirect",
                ErrorCode.RequestTimeTooSkewed to "RequestTimeTooSkewed",
                ErrorCode.RequestTimeout to "RequestTimeout",
                ErrorCode.ServiceUnavailable to "ServiceUnavailable",
                ErrorCode.SignatureDoesNotMatch to "SignatureDoesNotMatch",
                ErrorCode.SlowDown to "SlowDown",
                ErrorCode.TemporaryRedirect to "TemporaryRedirect",
                ErrorCode.Throttling to "Throttling",
                ErrorCode.TooManyBuckets to "TooManyBuckets",
                ErrorCode.NoSuchObjectLockConfiguration to "ObjectLockConfigurationNotFoundError",
                ErrorCode.Unknown to "Unknown",
            )
            named.forEach { (code, value) -> code.value shouldBe value }
        }

        test("is read when it is a name") {
            ErrorCode.parseOrNull("NoSuchKey") shouldBe ErrorCode.NoSuchKey
            ErrorCode.parseOrNull("Some.Code-1_2")?.value shouldBe "Some.Code-1_2"
            listOf("", "a b", "a<b", "a".repeat(TOO_LONG)).forEach { text -> ErrorCode.parseOrNull(text) shouldBe null }
        }
    }

    context("the other failures") {
        test("are classified and show what failed without the untrusted text") {
            val failures: List<Pair<Failure, FailureClass>> = listOf(
                Failure.Transport("ConnectException", isSent = false) to FailureClass.Transient,
                Failure.Transport("SocketException", isSent = true, isTimeout = true) to FailureClass.Uncertain,
                Failure.Tls("untrusted") to FailureClass.Permanent,
                Failure.ChecksumMismatch(ChecksumAlgorithm.Crc32c, expected = "a", actual = "b") to
                    FailureClass.Transient,
                Failure.Credentials("none") to FailureClass.Permanent,
                Failure.Rejected("circuit-open") to FailureClass.Transient,
                Failure.Refused("plain http") to FailureClass.Permanent,
                Failure.Malformed("not xml") to FailureClass.Permanent,
                Failure.TooLarge(1L) to FailureClass.Permanent,
                Failure.Invalid(empty) to FailureClass.Permanent,
                Failure.Storage("disk full") to FailureClass.Permanent,
                Failure.Closed to FailureClass.Permanent,
            )
            failures.forEach { (failure, classification) ->
                failure.classification shouldBe classification
                failure.message.isNotEmpty() shouldBe true
                failure.toString() shouldNotContain "\u0007"
            }
            Failure.Transport("x\u0007", isSent = false).message shouldBe "The connection to S3 failed: x\\u{0007}"
            Failure
                .Transport("x", isSent = false, isTimeout = true)
                .message shouldBe "The connection to S3 timed out: x"
        }

        test("equal failures of the same values") {
            val pairs: List<Pair<Failure, Failure>> = listOf(
                Failure.Transport("a", isSent = true) to Failure.Transport("a", isSent = true),
                Failure.Tls("a") to Failure.Tls("a"),
                Failure.ChecksumMismatch(ChecksumAlgorithm.Crc32, expected = "a", actual = "b") to
                    Failure.ChecksumMismatch(ChecksumAlgorithm.Crc32, expected = "a", actual = "b"),
                Failure.Credentials("a") to Failure.Credentials("a"),
                Failure.Rejected("a") to Failure.Rejected("a"),
                Failure.Refused("a") to Failure.Refused("a"),
                Failure.Malformed("a") to Failure.Malformed("a"),
                Failure.TooLarge(1L) to Failure.TooLarge(1L),
                Failure.Invalid(empty) to Failure.Invalid(empty),
                Failure.Storage("a") to Failure.Storage("a"),
            )
            val different: List<Pair<Failure, Failure>> = listOf(
                Failure.Transport("a", isSent = true) to Failure.Transport("b", isSent = true),
                Failure.Transport("a", isSent = true) to Failure.Transport("a", isSent = false),
                Failure.Transport("a", isSent = true) to Failure.Transport("a", isSent = true, isTimeout = true),
                Failure.ChecksumMismatch(ChecksumAlgorithm.Crc32, expected = "a", actual = "b") to
                    Failure.ChecksumMismatch(ChecksumAlgorithm.Crc32c, expected = "a", actual = "b"),
                Failure.ChecksumMismatch(ChecksumAlgorithm.Crc32, expected = "a", actual = "b") to
                    Failure.ChecksumMismatch(ChecksumAlgorithm.Crc32, expected = "c", actual = "b"),
                Failure.ChecksumMismatch(ChecksumAlgorithm.Crc32, expected = "a", actual = "b") to
                    Failure.ChecksumMismatch(ChecksumAlgorithm.Crc32, expected = "a", actual = "c"),
            )
            different.forEach { (first, second) -> (first == second) shouldBe false }
            pairs.forEach { (first, second) ->
                (first == second) shouldBe true
                first.hashCode() shouldBe second.hashCode()
                (first == Failure.Closed) shouldBe false
            }
        }

        test("are carried by an exception") {
            FailureException(Failure.Closed).failure shouldBe Failure.Closed
            FailureException(Failure.Closed).message shouldBe "The client is closed"
        }
    }
})

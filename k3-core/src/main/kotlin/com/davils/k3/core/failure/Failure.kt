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

package com.davils.k3.core.failure

import com.davils.k3.core.checksum.ChecksumAlgorithm
import com.davils.k3.core.model.Region
import com.davils.kore.core.annotation.DavilsInternal
import com.davils.kore.core.text.SafeText
import com.davils.kore.core.validation.report.ValidationReport

private const val NOT_MODIFIED: Int = 304
private const val FORBIDDEN: Int = 403
private const val NOT_FOUND: Int = 404
private const val METHOD_NOT_ALLOWED: Int = 405
private const val CONFLICT: Int = 409
private const val PRECONDITION_FAILED: Int = 412
private const val RANGE_NOT_SATISFIABLE: Int = 416
private const val NOT_IMPLEMENTED: Int = 501
private const val HASH_FACTOR: Int = 31

/**
 * Why a call of K3 failed. Every failure is a value; its [message] never carries a secret, a key, a body or untrusted
 * text other than through [SafeText].
 *
 * @since 1.0.0
 */
public sealed interface Failure {
    /**
     * Whether the call may succeed when it is made again.
     *
     * @since 1.0.0
     */
    public val classification: FailureClass

    /**
     * What went wrong, for people.
     *
     * @since 1.0.0
     */
    public val message: String

    /**
     * S3 answered with an error.
     *
     * @property status the status code of the answer.
     * @property code the code of the error, or [ErrorCode.Unknown] if S3 sent none.
     * @param detail the message of the error as S3 sent it.
     * @property requestId the `x-amz-request-id` of the answer.
     * @property extendedRequestId the `x-amz-id-2` of the answer.
     * @property region the region S3 named for the bucket, such as in a redirect.
     * @since 1.0.0
     */
    public class Service(
        public val status: Int,
        public val code: ErrorCode,
        detail: String = "",
        public val requestId: String? = null,
        public val extendedRequestId: String? = null,
        public val region: Region? = null,
    ) : Failure {
        /**
         * The message of the error as S3 sent it, shown through [SafeText].
         *
         * @since 1.0.0
         */
        public val detail: String = SafeText.text(detail)

        override val classification: FailureClass
            get() = FailureClass.Transient.takeIf { code.isTransient || status >= SERVER_ERROR }
                ?: FailureClass.Permanent

        override val message: String
            get() {
                val prefix = "S3 answered $status $code"
                if (detail.isEmpty()) return prefix
                return "$prefix: $detail"
            }

        /**
         * Whether the bucket, the key, the version or the upload does not exist.
         *
         * @since 1.0.0
         */
        public val isNotFound: Boolean get() = status == NOT_FOUND

        /**
         * Whether access was denied.
         *
         * @since 1.0.0
         */
        public val isForbidden: Boolean get() = status == FORBIDDEN

        /**
         * Whether the request conflicts with the state of the bucket, such as a bucket that is not empty.
         *
         * @since 1.0.0
         */
        public val isConflict: Boolean get() = status == CONFLICT

        /**
         * Whether a condition of the request did not hold: `If-Match`, `If-None-Match` or their time forms.
         *
         * @since 1.0.0
         */
        public val isPreconditionFailed: Boolean
            get() = status == PRECONDITION_FAILED ||
                status == NOT_MODIFIED ||
                code == ErrorCode.ConditionalRequestConflict

        /**
         * Whether the requested range lies outside the object.
         *
         * @since 1.0.0
         */
        public val isRangeNotSatisfiable: Boolean get() = status == RANGE_NOT_SATISFIABLE

        /**
         * Whether the service does not implement the operation.
         *
         * @since 1.0.0
         */
        public val isUnsupported: Boolean
            get() = status == NOT_IMPLEMENTED || status == METHOD_NOT_ALLOWED || code == ErrorCode.NotImplemented

        override fun equals(other: Any?): Boolean = other is Service &&
            other.status == status &&
            other.code == code &&
            other.detail == detail &&
            other.requestId == requestId &&
            other.extendedRequestId == extendedRequestId &&
            other.region == region

        override fun hashCode(): Int = listOf(status, code, detail, requestId, extendedRequestId, region).hashCode()

        override fun toString(): String = "Service($message, requestId=${SafeText.text(requestId.orEmpty())})"

        private companion object {
            private const val SERVER_ERROR: Int = 500
        }
    }

    /**
     * The connection failed or timed out.
     *
     * @param reason what failed, such as the simple name of the exception.
     * @property isSent whether the request may have reached S3, which makes the outcome of a call uncertain.
     * @property isTimeout whether a time limit ran out.
     * @since 1.0.0
     */
    public class Transport(
        reason: String,
        public val isSent: Boolean,
        public val isTimeout: Boolean = false,
    ) : Failure {
        /**
         * The reason, shown through [SafeText].
         *
         * @since 1.0.0
         */
        public val reason: String = SafeText.text(reason)

        override val classification: FailureClass
            get() = FailureClass.Uncertain.takeIf { isSent } ?: FailureClass.Transient

        override val message: String
            get() = "The connection to S3 ${"timed out".takeIf { isTimeout } ?: "failed"}: $reason"

        override fun equals(other: Any?): Boolean =
            other is Transport && other.reason == reason && other.isSent == isSent && other.isTimeout == isTimeout

        override fun hashCode(): Int = listOf(reason, isSent, isTimeout).hashCode()

        override fun toString(): String = "Transport($message, isSent=$isSent)"
    }

    /**
     * The TLS handshake failed, such as for a certificate that is not trusted or does not name the host.
     *
     * @param reason what failed.
     * @since 1.0.0
     */
    public class Tls(reason: String) : Failure {
        /**
         * The reason, shown through [SafeText].
         *
         * @since 1.0.0
         */
        public val reason: String = SafeText.text(reason)

        override val classification: FailureClass get() = FailureClass.Permanent

        override val message: String get() = "The TLS handshake with S3 failed: $reason"

        override fun equals(other: Any?): Boolean = other is Tls && other.reason == reason

        override fun hashCode(): Int = reason.hashCode()

        override fun toString(): String = "Tls($reason)"
    }

    /**
     * The checksum of what was received does not match the checksum S3 sent with it.
     *
     * @property algorithm the algorithm.
     * @property expected the checksum S3 sent.
     * @property actual the checksum of the bytes K3 received.
     * @since 1.0.0
     */
    public class ChecksumMismatch(
        public val algorithm: ChecksumAlgorithm,
        public val expected: String,
        public val actual: String,
    ) : Failure {
        override val classification: FailureClass get() = FailureClass.Transient

        override val message: String
            get() = "The ${algorithm.wireName} checksum is ${SafeText.text(actual)}, but S3 sent " +
                SafeText.text(expected)

        override fun equals(other: Any?): Boolean = other is ChecksumMismatch &&
            other.algorithm == algorithm &&
            other.expected == expected &&
            other.actual == actual

        override fun hashCode(): Int = (algorithm.hashCode() * HASH_FACTOR + expected.hashCode()) *
            HASH_FACTOR +
            actual.hashCode()

        override fun toString(): String = "ChecksumMismatch($message)"
    }

    /**
     * No credentials could be resolved, or the provider failed.
     *
     * @param reason why, never a secret.
     * @since 1.0.0
     */
    public class Credentials(reason: String) : Failure {
        /**
         * The reason, shown through [SafeText].
         *
         * @since 1.0.0
         */
        public val reason: String = SafeText.text(reason)

        override val classification: FailureClass get() = FailureClass.Permanent

        override val message: String get() = "No credentials: $reason"

        override fun equals(other: Any?): Boolean = other is Credentials && other.reason == reason

        override fun hashCode(): Int = reason.hashCode()

        override fun toString(): String = "Credentials($reason)"
    }

    /**
     * The resilience of the client refused the call before it was sent: an open circuit breaker, a full bulkhead or
     * an exhausted rate limit.
     *
     * @property kind which protection refused it, such as `circuit-open`.
     * @since 1.0.0
     */
    public class Rejected(public val kind: String) : Failure {
        override val classification: FailureClass get() = FailureClass.Transient

        override val message: String get() = "The call was rejected before it was sent: ${SafeText.text(kind)}"

        override fun equals(other: Any?): Boolean = other is Rejected && other.kind == kind

        override fun hashCode(): Int = kind.hashCode()

        override fun toString(): String = "Rejected(${SafeText.text(kind)})"
    }

    /**
     * K3 refused to send the call, such as to a destination that is not allowed or over plain HTTP without consent.
     *
     * @param reason why.
     * @since 1.0.0
     */
    public class Refused(reason: String) : Failure {
        /**
         * The reason, shown through [SafeText].
         *
         * @since 1.0.0
         */
        public val reason: String = SafeText.text(reason)

        override val classification: FailureClass get() = FailureClass.Permanent

        override val message: String get() = "The call was refused: $reason"

        override fun equals(other: Any?): Boolean = other is Refused && other.reason == reason

        override fun hashCode(): Int = reason.hashCode()

        override fun toString(): String = "Refused($reason)"
    }

    /**
     * The answer could not be read: a document that is not well-formed, a header of the wrong form or an event stream
     * whose framing is broken.
     *
     * @param reason what could not be read.
     * @since 1.0.0
     */
    public class Malformed(reason: String) : Failure {
        /**
         * The reason, shown through [SafeText].
         *
         * @since 1.0.0
         */
        public val reason: String = SafeText.text(reason)

        override val classification: FailureClass get() = FailureClass.Permanent

        override val message: String get() = "The answer of S3 could not be read: $reason"

        override fun equals(other: Any?): Boolean = other is Malformed && other.reason == reason

        override fun hashCode(): Int = reason.hashCode()

        override fun toString(): String = "Malformed($reason)"
    }

    /**
     * The answer was larger than the limit the client reads.
     *
     * @property limit the limit in bytes.
     * @since 1.0.0
     */
    public class TooLarge(public val limit: Long) : Failure {
        override val classification: FailureClass get() = FailureClass.Permanent

        override val message: String get() = "The answer of S3 is larger than $limit bytes"

        override fun equals(other: Any?): Boolean = other is TooLarge && other.limit == limit

        override fun hashCode(): Int = limit.hashCode()

        override fun toString(): String = "TooLarge($limit)"
    }

    /**
     * The input of the call is not valid, such as options that exclude each other.
     *
     * @property report every problem of the input.
     * @since 1.0.0
     */
    public class Invalid(public val report: ValidationReport) : Failure {
        override val classification: FailureClass get() = FailureClass.Permanent

        override val message: String get() = "The input is not valid: $report"

        override fun equals(other: Any?): Boolean = other is Invalid && other.report == report

        override fun hashCode(): Int = report.hashCode()

        override fun toString(): String = "Invalid($report)"
    }

    /**
     * The local file system of a transfer failed.
     *
     * @param reason what failed.
     * @since 1.0.0
     */
    public class Storage(reason: String) : Failure {
        /**
         * The reason, shown through [SafeText].
         *
         * @since 1.0.0
         */
        public val reason: String = SafeText.text(reason)

        override val classification: FailureClass get() = FailureClass.Permanent

        override val message: String get() = "The local storage failed: $reason"

        override fun equals(other: Any?): Boolean = other is Storage && other.reason == reason

        override fun hashCode(): Int = reason.hashCode()

        override fun toString(): String = "Storage($reason)"
    }

    /**
     * The client was closed.
     *
     * @since 1.0.0
     */
    public data object Closed : Failure {
        override val classification: FailureClass get() = FailureClass.Permanent

        override val message: String get() = "The client is closed"
    }
}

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

import com.davils.kore.core.annotation.DavilsInternal
import com.davils.kore.core.text.SafeText

private const val MAX_LENGTH: Int = 256

/**
 * The code of an error S3 answered with, such as `NoSuchKey`. The named values are those K3 acts on; every other
 * code a service sends is kept as it is.
 *
 * @property value the code.
 * @since 1.0.0
 */
@JvmInline
public value class ErrorCode private constructor(public val value: String) {
    /**
     * Whether S3 asks the caller to slow down.
     *
     * @since 1.0.0
     */
    public val isThrottling: Boolean get() = value in throttling

    /**
     * Whether the same request may succeed later: throttling, an internal error, an unavailable service or a timeout.
     *
     * @since 1.0.0
     */
    public val isTransient: Boolean get() = isThrottling || value in transient

    /**
     * Whether S3 says the request went to the wrong region or endpoint.
     *
     * @since 1.0.0
     */
    public val isRedirect: Boolean get() = value in redirects

    override fun toString(): String = SafeText.text(value)

    /**
     * The codes K3 acts on and reading of others.
     *
     * @since 1.0.0
     */
    public companion object {
        /**
         * `AccessDenied`.
         *
         * @since 1.0.0
         */
        public val AccessDenied: ErrorCode = ErrorCode("AccessDenied")

        /**
         * `AccountProblem`.
         *
         * @since 1.0.0
         */
        public val AccountProblem: ErrorCode = ErrorCode("AccountProblem")

        /**
         * `AuthorizationHeaderMalformed`.
         *
         * @since 1.0.0
         */
        public val AuthorizationHeaderMalformed: ErrorCode = ErrorCode("AuthorizationHeaderMalformed")

        /**
         * `BadDigest`.
         *
         * @since 1.0.0
         */
        public val BadDigest: ErrorCode = ErrorCode("BadDigest")

        /**
         * `BucketAlreadyExists`.
         *
         * @since 1.0.0
         */
        public val BucketAlreadyExists: ErrorCode = ErrorCode("BucketAlreadyExists")

        /**
         * `BucketAlreadyOwnedByYou`.
         *
         * @since 1.0.0
         */
        public val BucketAlreadyOwnedByYou: ErrorCode = ErrorCode("BucketAlreadyOwnedByYou")

        /**
         * `BucketNotEmpty`.
         *
         * @since 1.0.0
         */
        public val BucketNotEmpty: ErrorCode = ErrorCode("BucketNotEmpty")

        /**
         * `ConditionalRequestConflict`.
         *
         * @since 1.0.0
         */
        public val ConditionalRequestConflict: ErrorCode = ErrorCode("ConditionalRequestConflict")

        /**
         * `EntityTooLarge`.
         *
         * @since 1.0.0
         */
        public val EntityTooLarge: ErrorCode = ErrorCode("EntityTooLarge")

        /**
         * `EntityTooSmall`.
         *
         * @since 1.0.0
         */
        public val EntityTooSmall: ErrorCode = ErrorCode("EntityTooSmall")

        /**
         * `ExpiredToken`.
         *
         * @since 1.0.0
         */
        public val ExpiredToken: ErrorCode = ErrorCode("ExpiredToken")

        /**
         * `IllegalLocationConstraintException`.
         *
         * @since 1.0.0
         */
        public val IllegalLocationConstraintException: ErrorCode = ErrorCode("IllegalLocationConstraintException")

        /**
         * `InternalError`.
         *
         * @since 1.0.0
         */
        public val InternalError: ErrorCode = ErrorCode("InternalError")

        /**
         * `InvalidAccessKeyId`.
         *
         * @since 1.0.0
         */
        public val InvalidAccessKeyId: ErrorCode = ErrorCode("InvalidAccessKeyId")

        /**
         * `InvalidArgument`.
         *
         * @since 1.0.0
         */
        public val InvalidArgument: ErrorCode = ErrorCode("InvalidArgument")

        /**
         * `InvalidBucketName`.
         *
         * @since 1.0.0
         */
        public val InvalidBucketName: ErrorCode = ErrorCode("InvalidBucketName")

        /**
         * `InvalidBucketState`.
         *
         * @since 1.0.0
         */
        public val InvalidBucketState: ErrorCode = ErrorCode("InvalidBucketState")

        /**
         * `InvalidDigest`.
         *
         * @since 1.0.0
         */
        public val InvalidDigest: ErrorCode = ErrorCode("InvalidDigest")

        /**
         * `InvalidObjectState`.
         *
         * @since 1.0.0
         */
        public val InvalidObjectState: ErrorCode = ErrorCode("InvalidObjectState")

        /**
         * `InvalidPart`.
         *
         * @since 1.0.0
         */
        public val InvalidPart: ErrorCode = ErrorCode("InvalidPart")

        /**
         * `InvalidPartOrder`.
         *
         * @since 1.0.0
         */
        public val InvalidPartOrder: ErrorCode = ErrorCode("InvalidPartOrder")

        /**
         * `InvalidRange`.
         *
         * @since 1.0.0
         */
        public val InvalidRange: ErrorCode = ErrorCode("InvalidRange")

        /**
         * `InvalidRequest`.
         *
         * @since 1.0.0
         */
        public val InvalidRequest: ErrorCode = ErrorCode("InvalidRequest")

        /**
         * `InvalidStorageClass`.
         *
         * @since 1.0.0
         */
        public val InvalidStorageClass: ErrorCode = ErrorCode("InvalidStorageClass")

        /**
         * `InvalidToken`.
         *
         * @since 1.0.0
         */
        public val InvalidToken: ErrorCode = ErrorCode("InvalidToken")

        /**
         * `KeyTooLongError`.
         *
         * @since 1.0.0
         */
        public val KeyTooLongError: ErrorCode = ErrorCode("KeyTooLongError")

        /**
         * `MalformedXML`.
         *
         * @since 1.0.0
         */
        public val MalformedXML: ErrorCode = ErrorCode("MalformedXML")

        /**
         * `MethodNotAllowed`.
         *
         * @since 1.0.0
         */
        public val MethodNotAllowed: ErrorCode = ErrorCode("MethodNotAllowed")

        /**
         * `MissingContentLength`.
         *
         * @since 1.0.0
         */
        public val MissingContentLength: ErrorCode = ErrorCode("MissingContentLength")

        /**
         * `NoSuchBucket`.
         *
         * @since 1.0.0
         */
        public val NoSuchBucket: ErrorCode = ErrorCode("NoSuchBucket")

        /**
         * `NoSuchBucketPolicy`.
         *
         * @since 1.0.0
         */
        public val NoSuchBucketPolicy: ErrorCode = ErrorCode("NoSuchBucketPolicy")

        /**
         * `NoSuchCORSConfiguration`.
         *
         * @since 1.0.0
         */
        public val NoSuchCORSConfiguration: ErrorCode = ErrorCode("NoSuchCORSConfiguration")

        /**
         * `NoSuchKey`.
         *
         * @since 1.0.0
         */
        public val NoSuchKey: ErrorCode = ErrorCode("NoSuchKey")

        /**
         * `NoSuchLifecycleConfiguration`.
         *
         * @since 1.0.0
         */
        public val NoSuchLifecycleConfiguration: ErrorCode = ErrorCode("NoSuchLifecycleConfiguration")

        /**
         * `NoSuchPublicAccessBlockConfiguration`.
         *
         * @since 1.0.0
         */
        public val NoSuchPublicAccessBlockConfiguration: ErrorCode = ErrorCode("NoSuchPublicAccessBlockConfiguration")

        /**
         * `NoSuchTagSet`.
         *
         * @since 1.0.0
         */
        public val NoSuchTagSet: ErrorCode = ErrorCode("NoSuchTagSet")

        /**
         * `NoSuchUpload`.
         *
         * @since 1.0.0
         */
        public val NoSuchUpload: ErrorCode = ErrorCode("NoSuchUpload")

        /**
         * `NoSuchVersion`.
         *
         * @since 1.0.0
         */
        public val NoSuchVersion: ErrorCode = ErrorCode("NoSuchVersion")

        /**
         * `NoSuchWebsiteConfiguration`.
         *
         * @since 1.0.0
         */
        public val NoSuchWebsiteConfiguration: ErrorCode = ErrorCode("NoSuchWebsiteConfiguration")

        /**
         * `NotFound`, the code K3 gives an answer with status 404 and no body, such as the answer to a `HEAD`.
         *
         * @since 1.0.0
         */
        public val NotFound: ErrorCode = ErrorCode("NotFound")

        /**
         * `NotImplemented`.
         *
         * @since 1.0.0
         */
        public val NotImplemented: ErrorCode = ErrorCode("NotImplemented")

        /**
         * `NotModified`.
         *
         * @since 1.0.0
         */
        public val NotModified: ErrorCode = ErrorCode("NotModified")

        /**
         * `OperationAborted`.
         *
         * @since 1.0.0
         */
        public val OperationAborted: ErrorCode = ErrorCode("OperationAborted")

        /**
         * `PermanentRedirect`.
         *
         * @since 1.0.0
         */
        public val PermanentRedirect: ErrorCode = ErrorCode("PermanentRedirect")

        /**
         * `PreconditionFailed`.
         *
         * @since 1.0.0
         */
        public val PreconditionFailed: ErrorCode = ErrorCode("PreconditionFailed")

        /**
         * `Redirect`.
         *
         * @since 1.0.0
         */
        public val Redirect: ErrorCode = ErrorCode("Redirect")

        /**
         * `RequestTimeTooSkewed`.
         *
         * @since 1.0.0
         */
        public val RequestTimeTooSkewed: ErrorCode = ErrorCode("RequestTimeTooSkewed")

        /**
         * `RequestTimeout`.
         *
         * @since 1.0.0
         */
        public val RequestTimeout: ErrorCode = ErrorCode("RequestTimeout")

        /**
         * `ServerSideEncryptionConfigurationNotFoundError`.
         *
         * @since 1.0.0
         */
        public val ServerSideEncryptionConfigurationNotFoundError: ErrorCode = ErrorCode(
            "ServerSideEncryptionConfigurationNotFoundError",
        )

        /**
         * `ServiceUnavailable`.
         *
         * @since 1.0.0
         */
        public val ServiceUnavailable: ErrorCode = ErrorCode("ServiceUnavailable")

        /**
         * `SignatureDoesNotMatch`.
         *
         * @since 1.0.0
         */
        public val SignatureDoesNotMatch: ErrorCode = ErrorCode("SignatureDoesNotMatch")

        /**
         * `SlowDown`.
         *
         * @since 1.0.0
         */
        public val SlowDown: ErrorCode = ErrorCode("SlowDown")

        /**
         * `TemporaryRedirect`.
         *
         * @since 1.0.0
         */
        public val TemporaryRedirect: ErrorCode = ErrorCode("TemporaryRedirect")

        /**
         * `Throttling`.
         *
         * @since 1.0.0
         */
        public val Throttling: ErrorCode = ErrorCode("Throttling")

        /**
         * `TooManyBuckets`.
         *
         * @since 1.0.0
         */
        public val TooManyBuckets: ErrorCode = ErrorCode("TooManyBuckets")

        /**
         * `ObjectLockConfigurationNotFoundError`.
         *
         * @since 1.0.0
         */
        public val NoSuchObjectLockConfiguration: ErrorCode = ErrorCode("ObjectLockConfigurationNotFoundError")

        /**
         * `Unknown`, the code K3 gives an error S3 sent without one.
         *
         * @since 1.0.0
         */
        public val Unknown: ErrorCode = ErrorCode("Unknown")

        private val throttling: Set<String> = setOf(
            "SlowDown",
            "Throttling",
            "ThrottlingException",
            "RequestThrottled",
            "RequestLimitExceeded",
            "TooManyRequestsException",
            "BandwidthLimitExceeded",
            "ProvisionedThroughputExceededException",
        )

        private val transient: Set<String> = setOf(
            "InternalError",
            "ServiceUnavailable",
            "RequestTimeout",
            "RequestTimeTooSkewed",
            "OperationAborted",
        )

        private val redirects: Set<String> = setOf(
            "PermanentRedirect",
            "TemporaryRedirect",
            "Redirect",
            "AuthorizationHeaderMalformed",
            "IllegalLocationConstraintException",
        )

        /**
         * Reads [text] as an error code.
         *
         * @param text the code.
         * @return the code, or `null` if [text] is empty, longer than 256 characters or holds a character other than
         *   a letter, a digit, `.`, `-` or `_`.
         * @since 1.0.0
         */
        public fun parseOrNull(text: String): ErrorCode? {
            val isSized = text.length in 1..MAX_LENGTH
            val isShaped = text.all { character -> character.isLetterOrDigit() || character in ".-_" }
            return ErrorCode(text).takeIf { isSized && isShaped }
        }
    }
}

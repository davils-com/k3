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

import com.davils.k3.core.contract.error.ErrorBody
import com.davils.k3.core.failure.ErrorCode
import com.davils.k3.core.failure.Failure
import com.davils.k3.core.model.Region
import com.davils.kapi.runtime.client.call.CallFailure

private const val REQUEST_ID: String = "x-amz-request-id"
private const val EXTENDED_REQUEST_ID: String = "x-amz-id-2"
private const val BUCKET_REGION: String = "x-amz-bucket-region"
private const val UNDECODABLE: String = "the content coding of the answer could not be decoded"
private const val DESTINATION: String = "the destination was refused"

internal object Faults {
    private val statusCodes: Map<Int, ErrorCode> = mapOf(
        301 to ErrorCode.PermanentRedirect,
        304 to ErrorCode.NotModified,
        307 to ErrorCode.TemporaryRedirect,
        400 to ErrorCode.InvalidRequest,
        403 to ErrorCode.AccessDenied,
        404 to ErrorCode.NotFound,
        405 to ErrorCode.MethodNotAllowed,
        409 to ErrorCode.OperationAborted,
        412 to ErrorCode.PreconditionFailed,
        416 to ErrorCode.InvalidRange,
        500 to ErrorCode.InternalError,
        501 to ErrorCode.NotImplemented,
        503 to ErrorCode.ServiceUnavailable,
    )

    private val unsentCauses: Set<String> = setOf(
        "ConnectException",
        "UnknownHostException",
        "UnresolvedAddressException",
        "NoRouteToHostException",
        "PortUnreachableException",
    )

    private val tlsCauses: Set<String> = setOf(
        "SSLHandshakeException",
        "SSLPeerUnverifiedException",
        "SSLProtocolException",
        "SSLException",
        "CertificateException",
    )

    fun serviceOf(body: ErrorBody?, answer: Answer): Failure.Service {
        val status = answer.status
        val bodyRegion = body?.region
        return Failure.Service(
            status = status,
            code = body?.code?.let(ErrorCode::parseOrNull) ?: statusCodes[status] ?: ErrorCode.Unknown,
            detail = body?.message.orEmpty(),
            requestId = body?.requestId ?: answer.header(REQUEST_ID),
            extendedRequestId = answer.header(EXTENDED_REQUEST_ID) ?: body?.hostId,
            region = (answer.header(BUCKET_REGION) ?: bodyRegion)?.let(Region::parseOrNull),
        )
    }

    fun of(failure: CallFailure): Failure = when (failure) {
        is CallFailure.Unreachable -> unreachable(failure.cause)

        CallFailure.TimedOut -> Failure.Transport(reason = "the call timed out", isSent = true, isTimeout = true)

        is CallFailure.TooLarge -> Failure.TooLarge(failure.limit)

        is CallFailure.Encoding -> Failure.Malformed(UNDECODABLE)

        is CallFailure.DestinationRefused -> Failure.Refused(DESTINATION)

        is CallFailure.Rejected -> Failure.Rejected(failure.reason)

        is CallFailure.ParameterRefused, is CallFailure.PathRefused, is CallFailure.Unsent, is CallFailure.Aborted,
        CallFailure.CredentialMissing, is CallFailure.CredentialMalformed, CallFailure.BaseUrlMissing,
        is CallFailure.TooManyRedirects, CallFailure.CrossOrigin, is CallFailure.Framing,
        CallFailure.ChannelsNotInstalled, is CallFailure.ChannelFramesUnbounded, CallFailure.ChannelQueuesUnbounded,
        is CallFailure.ChannelSettingRefused, is CallFailure.HandshakeRefused,
        -> Failure.Refused("the transport refused the call")
    }

    private fun unreachable(cause: String): Failure {
        if (cause in tlsCauses) return Failure.Tls(cause)
        return Failure.Transport(reason = cause, isSent = cause !in unsentCauses)
    }
}

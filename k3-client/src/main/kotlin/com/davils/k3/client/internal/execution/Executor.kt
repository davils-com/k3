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

import com.davils.k3.auth.credentials.Credentials
import com.davils.k3.auth.credentials.CredentialsProvider
import com.davils.k3.auth.request.Method
import com.davils.k3.auth.signing.ChunkSigner
import com.davils.k3.auth.signing.PresignedRequest
import com.davils.k3.auth.signing.SignedRequest
import com.davils.k3.client.ClientConfiguration
import com.davils.k3.client.bucket.Session
import com.davils.k3.client.bucket.SessionMode
import com.davils.k3.client.internal.directory.SessionCreation
import com.davils.k3.client.internal.directory.Sessions
import com.davils.k3.core.failure.Failure
import com.davils.k3.core.model.BucketName
import com.davils.kapi.runtime.client.ApiClient
import com.davils.kapi.runtime.client.call.Call
import com.davils.kapi.runtime.client.call.Exchange
import com.davils.kapi.runtime.client.call.apiCall
import com.davils.kapi.runtime.core.conditional.HttpDate
import com.davils.kapi.runtime.core.header.RetryAfter
import com.davils.kapi.runtime.core.negotiation.MediaType
import com.davils.kore.core.failure.attempted
import com.davils.kore.core.failure.isolated
import com.davils.kore.core.outcome.Outcome
import com.davils.kore.kheck.Logger
import com.davils.kore.kheck.debug
import kotlinx.coroutines.flow.Flow
import kotlinx.io.bytestring.ByteString
import kotlinx.serialization.DeserializationStrategy
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

private const val HOST: String = "host"
private const val DATE: String = "date"
private const val RETRY_AFTER: String = "retry-after"
private const val CONTENT_ENCODING: String = "content-encoding"
private const val MAX_CORRECTIONS: Int = 2
private const val PROVIDER_FAILED: String = "the credentials provider failed"

internal class Executor(
    private val configuration: ClientConfiguration,
    private val api: ApiClient,
    private val guard: Guard,
    val lifecycle: Lifecycle,
    private val logger: Logger,
) {
    private val provider: CredentialsProvider = checkNotNull(configuration.credentials)

    private val corrections = Corrections(configuration, logger)

    private val signing = Signing(configuration, corrections)

    private val sessions = Sessions(now = corrections::now, create = ::sessionOf)

    suspend fun execute(request: Request): Outcome<Answer, Failure> = run(request) { answer -> Outcome.Success(answer) }

    suspend fun <T> decoded(request: Request, deserializer: DeserializationStrategy<T>): Outcome<T, Failure> =
        run(request) { answer -> Codec.decode(deserializer, answer) }

    suspend fun <T> streamed(
        request: Request,
        isVerified: Boolean,
        consume: suspend (Answer, Flow<ByteString>) -> T,
    ): Outcome<T, Failure> = exchanged(request) { call -> StreamRead(api, isVerified, consume).read(call) }

    suspend fun presign(request: Request, expiresIn: Duration): Outcome<PresignedRequest, Failure> = lifecycle.tracked {
        when (val credentials = resolved()) {
            is Outcome.Failure -> credentials
            is Outcome.Success -> presigned(request, credentials.value, expiresIn)
        }
    }

    private suspend fun presigned(
        request: Request,
        credentials: Credentials,
        expiresIn: Duration,
    ): Outcome<PresignedRequest, Failure> = when (val signed = sessions.signing(request, credentials)) {
        is Outcome.Failure -> {
            signed
        }

        is Outcome.Success -> {
            val presignable = sessions.presignable(signed.value)
            Outcome.Success(signing.presign(presignable.request, presignable.credentials, expiresIn))
        }
    }

    suspend fun <T> run(request: Request, interpret: (Answer) -> Outcome<T, Failure>): Outcome<T, Failure> =
        exchanged(request) { call -> sent(call, interpret) }

    suspend fun <T> exchanged(request: Request, send: suspend (Call) -> Sending<T>): Outcome<T, Failure> =
        lifecycle.tracked {
            val retried = guard.policy.retried(request)
            guard.run { attemptOf(request, retried, send) }
        }

    private suspend fun <T> attemptOf(
        request: Request,
        retried: Retries,
        send: suspend (Call) -> Sending<T>,
    ): Attempt<T> {
        val sending = corrected(request, send)
        val remaining = retried.takeUnless { sending.isFinal } ?: Retries.None
        return when (val outcome = sending.outcome) {
            is Outcome.Success -> Attempt.Succeeded(outcome.value)
            is Outcome.Failure -> failed(request, outcome.failure, remaining).copy(retryAfter = sending.retryAfter)
        }
    }

    private fun failed(request: Request, failure: Failure, retried: Retries): Attempt.Failed {
        val isRetryable = retried.isRetryable(failure)
        isolated {
            logger.debug {
                field(name = "client", value = configuration.name)
                field(name = "operation", value = request.operation)
                field(name = "failure", value = failure::class.simpleName.orEmpty())
                field(name = "retryable", value = isRetryable.toString())
                "an S3 call failed"
            }
        }
        return Attempt.Failed(failure, isRetryable)
    }

    private suspend fun <T> corrected(request: Request, send: suspend (Call) -> Sending<T>): Sending<T> {
        var sending = once(request, send)
        var count = 0
        while (count < MAX_CORRECTIONS && isCorrected(request, sending)) {
            count += 1
            sending = once(request, send)
        }
        return sending
    }

    private fun isCorrected(request: Request, sending: Sending<*>): Boolean {
        val failure = (sending.outcome as? Outcome.Failure)?.failure ?: return false
        val isCorrected = corrections.correct(request = request, failure = failure, serverTime = sending.serverTime)
        return isCorrected && request.isReplayable && !sending.isFinal
    }

    private suspend fun <T> once(request: Request, send: suspend (Call) -> Sending<T>): Sending<T> =
        when (val credentials = resolved()) {
            is Outcome.Failure -> Sending(credentials)
            is Outcome.Success -> sessionSent(request, credentials.value, send)
        }

    private suspend fun <T> sessionSent(
        request: Request,
        credentials: Credentials,
        send: suspend (Call) -> Sending<T>,
    ): Sending<T> = when (val signed = sessions.signing(request, credentials)) {
        is Outcome.Failure -> Sending(signed)
        is Outcome.Success -> signedAndSent(signed.value.request, signed.value.credentials, send)
    }

    private suspend fun sessionOf(bucket: BucketName): Outcome<Session, Failure> {
        val request = SessionCreation.requestOf(bucket, SessionMode.ReadWrite)
        val sending = corrected(request) { call -> sent(call, SessionCreation::sessionOf) }
        return sending.outcome
    }

    private suspend fun <T> signedAndSent(
        request: Request,
        credentials: Credentials,
        send: suspend (Call) -> Sending<T>,
    ): Sending<T> {
        val signed = signing.sign(request, credentials)
        val stream = request.content as? Content.Stream
        val signer = signed.chunks
        val chunked = signer?.let { found -> chunkedOf(stream, found) }
        val sending = send(callOf(request, signed, chunked))
        val thrown = chunked?.thrown
        if (thrown != null) throw thrown
        val isMisSized = chunked?.isMisSized == true
        return Sending(Outcome.Failure(Failure.Refused(MIS_SIZED))).takeIf { isMisSized } ?: sending
    }

    private suspend fun resolved(): Outcome<Credentials, Failure> {
        val result = attempted { provider.resolve() }
        return result.getOrNull() ?: Outcome.Failure(Failure.Credentials(PROVIDER_FAILED))
    }

    private fun callOf(request: Request, signed: SignedRequest, chunked: ChunkedBody?): Call =
        apiCall(operation = request.operation, method = request.method.wireName) {
            destination(signed.request.url)
            signed.request.headers.forEach { (name, value) -> if (name != HOST) header(name, value) }
            val unsigned = signing.unsignedOf(request)
            unsigned.forEach { (name, value) -> if (chunked == null || name != CONTENT_ENCODING) header(name, value) }
            if (request.safety != Safety.Unsafe) idempotent()
            when (val content = request.content) {
                Content.Empty -> {
                    if (request.method in bodied) body(MediaType.OctetStream, ByteString())
                }

                is Content.Bytes -> {
                    body(mediaTypeOf(content.mediaType), content.bytes)
                }

                is Content.Stream -> {
                    chunked?.let { body ->
                        val encodings = listOfNotNull(ChunkedBody.ENCODING, unsigned[CONTENT_ENCODING])
                        header(name = CONTENT_ENCODING, value = encodings.joinToString(","))
                        val mediaType = mediaTypeOf(content.mediaType)
                        upload(contentType = mediaType, chunks = body.encoded(), length = body.length)
                    }
                }
            }
        }

    private suspend fun <T> sent(call: Call, interpret: (Answer) -> Outcome<T, Failure>): Sending<T> =
        when (val exchange = api.execute(call)) {
            is Exchange.Failed -> Sending(Outcome.Failure(Faults.of(exchange.failure)))
            is Exchange.Answered -> answered(Answer(exchange.status, exchange.headers, exchange.content), interpret)
        }

    private fun <T> answered(answer: Answer, interpret: (Answer) -> Outcome<T, Failure>): Sending<T> {
        val serverTime = serverTimeOf(answer)
        if (!answer.isSuccess) return refused(answer, serverTime)
        return Sending(interpret(answer), serverTime)
    }

    companion object {
        private val bodied: Set<Method> = setOf(Method.Put, Method.Post)

        private const val MIS_SIZED: String = "the body was not of its declared length"

        fun refused(answer: Answer, serverTime: Instant?): Sending<Nothing> = Sending(
            outcome = Outcome.Failure(Codec.refusalOf(answer)),
            serverTime = serverTime,
            retryAfter = retryAfterOf(answer, serverTime),
        )

        private fun retryAfterOf(answer: Answer, serverTime: Instant?): Duration? {
            val now = serverTime?.let { time -> HttpDate(time.epochSeconds) }
            val parsed = answer.header(RETRY_AFTER)?.let { text -> RetryAfter.parseOrNull(text, now) }
            return when (parsed) {
                null -> null
                is RetryAfter.Delay -> parsed.seconds.seconds
                is RetryAfter.Date -> now?.let { found -> parsed.secondsFrom(found).seconds }
            }
        }

        fun serverTimeOf(answer: Answer): Instant? {
            val date = answer.header(DATE)?.let(HttpDate::parseOrNull) ?: return null
            return Instant.fromEpochSeconds(date.epochSeconds)
        }

        private fun chunkedOf(stream: Content.Stream?, signer: ChunkSigner): ChunkedBody? =
            stream?.let { content -> ChunkedBody(content, signer) }

        private fun mediaTypeOf(text: String?): MediaType = text?.let(MediaType::parseOrNull) ?: MediaType.OctetStream
    }
}

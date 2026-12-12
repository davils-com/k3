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

import com.davils.k3.auth.credentials.Credentials
import com.davils.k3.auth.request.QueryParameter
import com.davils.k3.client.bucket.Session
import com.davils.k3.client.internal.execution.Request
import com.davils.k3.core.failure.Failure
import com.davils.k3.core.model.BucketName
import com.davils.kore.core.outcome.Outcome
import com.davils.kore.core.outcome.flatMap
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

private const val SESSION_HEADER: String = "x-amz-s3session-token"
private const val SESSION_PARAMETER: String = "X-Amz-S3session-Token"
private const val MAX_SESSIONS: Int = 256
private const val UNUSABLE: String = "S3 created a session whose credentials cannot sign"
private val refreshAhead = 1.minutes

internal class Sessions(
    private val now: () -> Instant,
    private val create: suspend (BucketName) -> Outcome<Session, Failure>,
) {
    private val guard = Mutex()

    private val cached = LinkedHashMap<BucketName, Session>()

    suspend fun signing(request: Request, credentials: Credentials): Outcome<SessionSigned, Failure> {
        val bucket = request.bucket?.takeIf { Directories.isSessionSigned(request) }
            ?: return Outcome.Success(SessionSigned(request, credentials))
        return sessionOf(bucket).flatMap { session -> signedBy(request, session) }
    }

    fun presignable(signed: SessionSigned): SessionSigned {
        val token = signed.request.headers[SESSION_HEADER] ?: return signed
        val request = signed.request.copy(
            headers = signed.request.headers - SESSION_HEADER,
            query = signed.request.query + QueryParameter(name = SESSION_PARAMETER, value = token),
        )
        return signed.copy(request = request)
    }

    private suspend fun sessionOf(bucket: BucketName): Outcome<Session, Failure> = guard.withLock {
        val fresh = cached[bucket]?.takeIf(::isFresh)
        fresh?.let { found -> Outcome.Success(found) } ?: created(bucket)
    }

    private suspend fun created(bucket: BucketName): Outcome<Session, Failure> {
        val outcome = create(bucket)
        (outcome as? Outcome.Success)?.let { created -> remember(bucket, created.value) }
        return outcome
    }

    private fun remember(bucket: BucketName, session: Session) {
        cached.entries.removeAll { (_, kept) -> !isFresh(kept) }
        val oldest = cached.keys.firstOrNull()?.takeIf { cached.size >= MAX_SESSIONS }
        oldest?.let(cached::remove)
        cached[bucket] = session
    }

    private fun isFresh(session: Session): Boolean = session.expiration - refreshAhead > now()

    private fun signedBy(request: Request, session: Session): Outcome<SessionSigned, Failure> {
        val credentials = Credentials.ofOrNull(session.accessKeyId, session.secretAccessKey)
            ?: return Outcome.Failure(Failure.Credentials(UNUSABLE))
        val token = session.token.reveal { characters -> String(characters) }
        val signed = request.copy(headers = request.headers + (SESSION_HEADER to token))
        return Outcome.Success(SessionSigned(signed, credentials))
    }
}

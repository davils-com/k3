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

@file:OptIn(DavilsExperimental::class)

package com.davils.k3.auth.credentials.internal

import com.davils.k3.auth.credentials.Credentials
import com.davils.k3.auth.credentials.CredentialsProvider
import com.davils.k3.core.failure.Failure
import com.davils.kore.core.annotation.DavilsExperimental
import com.davils.kore.core.concurrency.SingleFlight
import com.davils.kore.core.failure.isolated
import com.davils.kore.core.outcome.Outcome
import com.davils.kore.core.outcome.onFailure
import com.davils.kore.core.outcome.onSuccess
import com.davils.kore.kheck.Logger
import com.davils.kore.kheck.debug
import java.util.concurrent.atomic.AtomicReference
import kotlin.time.Clock
import kotlin.time.Duration

private const val ACCESS_KEY: String = "access_key_id"
private const val EXPIRATION: String = "expiration"
private const val REASON: String = "reason"

internal class CachedProvider(
    private val provider: CredentialsProvider,
    private val clock: Clock,
    private val refreshBefore: Duration,
    logger: Logger,
) : CredentialsProvider {
    private val cached: AtomicReference<Credentials?> = AtomicReference(null)
    private val flight: SingleFlight<Unit, Outcome<Credentials, Failure.Credentials>> = SingleFlight()
    private val logger: Logger = logger.child("credentials")

    override suspend fun resolve(): Outcome<Credentials, Failure.Credentials> {
        val fresh = fresh() ?: return flight.run(Unit, ::refreshed)
        return Outcome.Success(fresh)
    }

    private suspend fun refreshed(): Outcome<Credentials, Failure.Credentials> {
        val resolved = provider.resolve()
        resolved.onFailure { failure ->
            isolated {
                logger.debug {
                    field(name = REASON, value = failure.reason)
                    "no S3 credentials could be resolved"
                }
            }
        }
        return resolved.onSuccess { credentials ->
            cached.set(credentials)
            isolated {
                logger.debug {
                    field(name = ACCESS_KEY, value = credentials.accessKeyId)
                    field(name = EXPIRATION, value = credentials.expiration?.toString())
                    "resolved fresh S3 credentials"
                }
            }
        }
    }

    private fun fresh(): Credentials? = cached.get()?.takeUnless { credentials ->
        credentials.isExpiredAt(clock.now(), refreshBefore)
    }
}

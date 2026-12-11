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

package com.davils.k3.auth.credentials

import com.davils.k3.auth.credentials.internal.CachedProvider
import com.davils.k3.auth.credentials.internal.ChainProvider
import com.davils.k3.auth.credentials.internal.EnvironmentProvider
import com.davils.knot.environment.Environment
import com.davils.kore.core.outcome.Outcome
import com.davils.kore.kheck.Logger
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes

private val DEFAULT_REFRESH: Duration = 5.minutes

/**
 * A provider that always resolves [credentials].
 *
 * @param credentials the credentials.
 * @return the provider.
 * @since 1.0.0
 */
public fun staticCredentials(credentials: Credentials): CredentialsProvider =
    CredentialsProvider { Outcome.Success(credentials) }

/**
 * A provider that reads `AWS_ACCESS_KEY_ID`, `AWS_SECRET_ACCESS_KEY` and `AWS_SESSION_TOKEN` from [environment] on
 * every call.
 *
 * @param environment the environment, the variables of the process by default.
 * @return the provider.
 * @since 1.0.0
 */
public fun environmentCredentials(environment: Environment = Environment.SYSTEM): CredentialsProvider =
    EnvironmentProvider(environment)

/**
 * A provider that asks [providers] in order and resolves the first credentials one of them finds.
 *
 * @param providers the providers, at least one.
 * @return the provider; it fails with the reasons of every provider when none finds credentials.
 * @throws IllegalArgumentException if [providers] is empty.
 * @since 1.0.0
 */
public fun credentialsChain(vararg providers: CredentialsProvider): CredentialsProvider =
    ChainProvider(providers.toList())

/**
 * A provider that keeps the credentials of [provider] until they are about to expire. Concurrent callers share one
 * refresh; a failed refresh is not cached.
 *
 * @param provider the provider to cache.
 * @param clock the clock that decides when credentials are stale.
 * @param refreshBefore how long before their expiration credentials are refreshed.
 * @param logger the logger of refreshes; it never sees a secret.
 * @return the provider.
 * @since 1.0.0
 */
public fun cachedCredentials(
    provider: CredentialsProvider,
    clock: Clock = Clock.System,
    refreshBefore: Duration = DEFAULT_REFRESH,
    logger: Logger = Logger.None,
): CredentialsProvider = CachedProvider(
    provider = provider,
    clock = clock,
    refreshBefore = refreshBefore,
    logger = logger,
)

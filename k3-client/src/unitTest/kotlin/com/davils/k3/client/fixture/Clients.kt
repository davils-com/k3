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

package com.davils.k3.client.fixture

import com.davils.k3.auth.credentials.Credentials
import com.davils.k3.auth.credentials.staticCredentials
import com.davils.k3.client.Client
import com.davils.k3.client.ClientBuilder
import com.davils.k3.client.ResilienceBuilder
import com.davils.k3.client.client
import com.davils.k3.core.endpoint.Endpoint
import com.davils.k3.core.model.BucketName
import com.davils.kontinuity.core.backoff.fixed
import com.davils.krypt.core.SecretText
import io.kotest.matchers.nulls.shouldNotBeNull
import kotlin.time.Duration

internal const val ACCESS_KEY: String = "AKIAIOSFODNN7EXAMPLE"
internal const val SECRET_KEY: String = "wJalrXUtnFEMI/K7MDENG/bPxRfiCYEXAMPLEKEY"
internal val bucketName: BucketName = BucketName.parse("photos")

internal fun credentials(): Credentials =
    Credentials.ofOrNull(accessKeyId = ACCESS_KEY, secretAccessKey = SecretText.of(SECRET_KEY)).shouldNotBeNull()

internal fun mockClient(
    mock: S3Mock,
    attempts: Int = 4,
    protections: ResilienceBuilder.() -> Unit = {},
    configure: ClientBuilder.() -> Unit = {},
): Client = client(mock.engine) {
    endpoint = Endpoint.parse("http://localhost:9000")
    isPlainHttpAllowed = true
    credentials = staticCredentials(credentials())
    resilience {
        this.attempts = attempts
        backoff = fixed(Duration.ZERO)
        protections()
    }
    configure()
}

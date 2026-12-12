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

package com.davils.k3.client.credentials

import com.davils.k3.auth.credentials.staticCredentials
import com.davils.k3.client.fixture.value
import com.davils.k3.core.failure.Failure
import com.davils.k3.fixture.client.TestClients
import com.davils.k3.fixture.server.Docker
import com.davils.k3.fixture.server.Servers
import com.davils.kore.core.outcome.Outcome
import com.davils.krypt.core.SecretText
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldNotBe
import io.kotest.matchers.string.shouldContain
import io.kotest.matchers.types.shouldBeInstanceOf
import com.davils.k3.auth.credentials.Credentials as AuthCredentials

private const val ROLE: String = "arn:aws:iam::000000000000:role/k3"

class AssumeRoleIntegrationTest : FunSpec({
    context("an assumed role").config(enabledIf = { Docker.isAvailable }) {
        test("hand out temporary credentials that RustFS accepts for S3") {
            val role = assumeRole {
                roleArn = ROLE
                identity = RoleIdentity.Credentials(staticCredentials(TestClients.credentials))
                endpoint = Servers.plain.endpoint
                isPlainHttpAllowed = true
            }

            val resolved = role.use { provider -> provider.resolve() }
            val credentials = resolved.shouldBeInstanceOf<Outcome.Success<AuthCredentials>>().value

            credentials.sessionToken shouldNotBe null
            credentials.accessKeyId shouldNotBe TestClients.credentials.accessKeyId
            TestClients.plain(Servers.plain) { this.credentials = staticCredentials(credentials) }.use { client ->
                client.buckets.create(TestClients.bucket()).value()
            }
        }

        test("be refused for a web identity RustFS cannot verify") {
            val role = assumeRole {
                roleArn = ROLE
                identity = RoleIdentity.WebIdentity { Outcome.Success(SecretText.of("not-a-token")) }
                endpoint = Servers.plain.endpoint
                isPlainHttpAllowed = true
            }

            val refused = role.use { provider -> provider.resolve() }

            val failure = refused.shouldBeInstanceOf<Outcome.Failure<Failure.Credentials>>().failure
            failure.reason shouldContain "403"
        }
    }
})

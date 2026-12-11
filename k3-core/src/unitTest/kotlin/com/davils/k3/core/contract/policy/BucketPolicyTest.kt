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

package com.davils.k3.core.contract.policy

import com.davils.kore.core.annotation.DavilsInternal
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import io.kotest.matchers.string.shouldNotContain
import kotlinx.serialization.json.Json

private const val ACCOUNT: String = "arn:aws:iam::111122223333:root"
private const val BUCKET: String = "arn:aws:s3:::inventory"
private const val MAX_POLICY_LENGTH: Int = 20_480
private const val IP: String = "aws:SourceIp"

private val named = PolicyPrincipal.Named(
    accounts = listOf(ACCOUNT, "arn:aws:iam::444455556666:root"),
    services = listOf("logging.s3.amazonaws.com"),
    federated = listOf("cognito-identity.amazonaws.com"),
    canonicalUsers = listOf("79a59df900b949e55d96a1e698fbace"),
)

private val complete = BucketPolicy(
    id = "inventory-policy",
    statements = listOf(
        PolicyStatement(
            sid = "deny-outside",
            effect = PolicyEffect.Deny,
            principal = named,
            notActions = listOf("s3:GetObject", "s3:ListBucket"),
            notResources = listOf(BUCKET),
            conditions = mapOf("NotIpAddress" to mapOf(IP to listOf("192.0.2.0/24", "203.0.113.0/24"))),
        ),
        PolicyStatement(
            effect = PolicyEffect.Allow,
            notPrincipal = PolicyPrincipal.Named(accounts = listOf(ACCOUNT)),
            actions = listOf("s3:*"),
            resources = listOf("$BUCKET/*"),
            conditions = mapOf("Bool" to mapOf("aws:SecureTransport" to listOf("true"))),
        ),
    ),
)

class BucketPolicyTest : FunSpec({
    context("a policy") {
        test("round trips every part of its statements") {
            PolicyJson.decodeOrNull(PolicyJson.encode(complete)) shouldBe complete
        }

        test("always names the version of its language") {
            val text = PolicyJson.encode(BucketPolicy(statements = emptyList()))

            text shouldContain """"Version":"2012-10-17""""
        }

        test("writes a single value as a string and leaves empty parts out") {
            val text = PolicyJson.encode(complete)

            text shouldContain """"AWS":"$ACCOUNT""""
            text shouldContain """"aws:SecureTransport":"true""""
            text shouldNotContain """"Action":[]"""
        }

        test("reads a principal that is everyone") {
            val text = """{"Statement":[{"Effect":"Allow","Principal":"*","Action":"s3:GetObject"}]}"""

            val policy = PolicyJson.decodeOrNull(text).shouldNotBeNull()

            policy.statements.single().principal shouldBe PolicyPrincipal.Everyone
        }

        test("reads a principal that names everyone among the accounts") {
            val text = """{"Statement":[{"Effect":"Allow","Principal":{"AWS":"*"}}]}"""

            val policy = PolicyJson.decodeOrNull(text).shouldNotBeNull()

            policy.statements.single().principal shouldBe PolicyPrincipal.Named(accounts = listOf("*"))
        }

        test("round trips with every default written out") {
            val verbose = Json { encodeDefaults = true }
            val minimal = BucketPolicy(
                statements = listOf(PolicyStatement(effect = PolicyEffect.Allow)),
                version = "2008-10-17",
            )

            listOf(complete, minimal).forEach { policy ->
                val text = verbose.encodeToString(BucketPolicy.serializer(), policy)

                verbose.decodeFromString(BucketPolicy.serializer(), text) shouldBe policy
            }
        }

        test("refuses a principal that is a bare string other than everyone") {
            val text = """{"Statement":[{"Effect":"Allow","Principal":"$ACCOUNT"}]}"""

            PolicyJson.decodeOrNull(text) shouldBe null
        }

        test("refuses what is no policy, is too long or is no JSON") {
            PolicyJson.decodeOrNull("{}") shouldBe null
            PolicyJson.decodeOrNull("not json") shouldBe null
            PolicyJson.decodeOrNull(" ".repeat(MAX_POLICY_LENGTH + 1)) shouldBe null
            PolicyJson.decodeOrNull("""{"Statement":[{"Effect":"Allow","Action":[1]}]}""") shouldBe null
        }

        test("refuses a value that is an object") {
            val text = """{"Statement":[{"Effect":"Allow","Action":{"s3":"GetObject"}}]}"""

            PolicyJson.decodeOrNull(text) shouldBe null
        }
    }
})

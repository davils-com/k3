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

package com.davils.k3.client.internal.credentials

import com.davils.k3.core.failure.Failure
import com.davils.knot.environment.environment
import com.davils.kore.core.outcome.Outcome
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import kotlinx.io.bytestring.encodeToByteString

private const val SOURCE: String = "a test"
private const val ASSUME: String = "AssumeRole"
private const val FULL_URI: String = "AWS_CONTAINER_CREDENTIALS_FULL_URI"
private const val RELATIVE_URI: String = "AWS_CONTAINER_CREDENTIALS_RELATIVE_URI"

private fun refused(text: String) {
    val outcome = ServedDocuments.credentialsOf(text = text, source = SOURCE)
    outcome.shouldBeInstanceOf<Outcome.Failure<Failure.Credentials>>()
}

class CredentialDocumentsTest : FunSpec({
    test("reads served credentials only from a successful object with text fields") {
        val document = """{"AccessKeyId":"AKIA1","SecretAccessKey":"s"}"""
        val served = ServedDocuments.credentialsOf(text = document, source = SOURCE)
        served.shouldBeInstanceOf<Outcome.Success<*>>()
        refused("[]")
        refused("{")
        refused("""{"Code":"Expired","AccessKeyId":"AKIA1","SecretAccessKey":"s"}""")
        refused("""{"AccessKeyId":1,"SecretAccessKey":"s"}""")
        refused("""{"SecretAccessKey":"s"}""")
        refused("""{"AccessKeyId":"AKIA1"}""")
        refused("""{"AccessKeyId":" ","SecretAccessKey":"s"}""")
    }

    test("keeps credentials whose expiration cannot be read without one") {
        val issued = Issued.credentialsOf(
            accessKeyId = "AKIA1",
            secretAccessKey = "s",
            token = "t",
            expiration = "soon",
        )
        issued.shouldNotBeNull().expiration.shouldBeNull()
    }

    test("reads the credentials of STS only from the response of the action") {
        val wrongRoot = "<Other><AssumeRoleResult/></Other>"
        RoleDocuments.credentialsOf(wrongRoot.encodeToByteString(), ASSUME).shouldBeNull()
        val empty = "<AssumeRoleResponse><AssumeRoleResult/></AssumeRoleResponse>"
        RoleDocuments.credentialsOf(empty.encodeToByteString(), ASSUME).shouldBeNull()
        val bare = "<AssumeRoleResponse/>"
        RoleDocuments.credentialsOf(bare.encodeToByteString(), ASSUME).shouldBeNull()
    }

    test("finds the endpoint of a container only where it is trusted") {
        ContainerTarget.of(environment { layer(mapOf(RELATIVE_URI to "v2/no-slash")) }).shouldBeNull()
        ContainerTarget.of(environment { layer(mapOf(RELATIVE_URI to " ")) }).shouldBeNull()
        val secured = ContainerTarget.of(environment { layer(mapOf(FULL_URI to "https://creds.example")) })
        secured.shouldNotBeNull().url shouldBe "https://creds.example"
        ContainerTarget.of(environment { layer(mapOf(FULL_URI to "http://[::1]:8080/c")) }).shouldNotBeNull()
        ContainerTarget.of(environment { layer(mapOf(FULL_URI to "not a url")) }).shouldBeNull()
        ContainerTarget.authorizationOf(environment {}).shouldBeNull()
    }
})

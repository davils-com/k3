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

package com.davils.k3.core.contract

import com.davils.k3.core.contract.fixture.contractSamples
import com.davils.k3.core.contract.fixture.moreContractSamples
import com.davils.k3.core.contract.session.SessionCredentials
import com.davils.k3.core.xml.S3Xml
import com.davils.kore.core.annotation.DavilsInternal
import com.davils.kxml.serialization.XmlFormat
import com.davils.kxml.serialization.XmlNamespaceMatching
import com.davils.kxml.serialization.XmlNamingStrategy
import com.davils.kxml.serialization.xmlFormat
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldNotContain
import kotlin.time.Instant

private const val HIDDEN_VALUE: String = "session-secret-placeholder"

private val complete: XmlFormat = xmlFormat {
    namespace = S3Xml.NAMESPACE
    namespaceMatching = XmlNamespaceMatching.LocalName
    namingStrategy = XmlNamingStrategy.PascalCase
    polymorphism = S3Xml.format.configuration.polymorphism
    isDefaultEncoded = true
}

class ContractTest : FunSpec({
    context("every document of S3") {
        (contractSamples + moreContractSamples).forEach { sample ->
            test("round trips <${sample.root}> in full and with its required parts only") {
                listOf(S3Xml.format, complete).forEach { format ->
                    sample.fullAfter(format) shouldBe sample.full
                    sample.minimalAfter(format) shouldBe sample.minimal
                }
            }

            test("compares and describes <${sample.root}> by value") {
                val again = sample.fullAfter(S3Xml.format)
                again.hashCode() shouldBe sample.full.hashCode()
                again.toString() shouldBe sample.full.toString()
                (sample.full == Any()) shouldBe false
                sample.minimal.toString().isNotEmpty() shouldBe true
            }

            test("reads an empty <${sample.root}> only when nothing in it is required") {
                sample.isEmptyAccepted(S3Xml.format) shouldBe !sample.hasRequired
            }
        }
    }

    context("session credentials") {
        test("keep their secrets out of their description") {
            val credentials = SessionCredentials(
                sessionToken = HIDDEN_VALUE,
                secretAccessKey = HIDDEN_VALUE,
                accessKeyId = "access-key-placeholder",
                expiration = Instant.parse("2026-11-13T10:15:30Z"),
            )

            credentials.toString() shouldNotContain HIDDEN_VALUE
        }
    }
})

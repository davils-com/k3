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

package com.davils.k3.auth.request

import com.davils.k3.auth.fixture.AwsExamples
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import io.kotest.matchers.string.shouldContain
import io.kotest.matchers.string.shouldNotContain

private const val HIDDEN_VERSION: String = "hidden-version"
private const val VERSION_ID: String = "versionId"
private val target = AwsExamples.virtual("a b")

class HttpRequestTest : FunSpec({
    context("requests") {
        test("name their headers in lower case") {
            val request = HttpRequest(Method.Head, target, headers = mapOf("Content-Type" to "text/plain"))
            val added = request.withHeaders(mapOf("X-Amz-Meta-Owner" to "team"))

            added.headers shouldBe mapOf("content-type" to "text/plain", "x-amz-meta-owner" to "team")
            shouldThrow<IllegalArgumentException> {
                HttpRequest(Method.Get, target, headers = mapOf("A" to "1", "a" to "2"))
            }
        }

        test("write their query encoded") {
            val request = HttpRequest(Method.Delete, target)
                .withQuery(listOf(QueryParameter(name = VERSION_ID, value = "a/b"), QueryParameter("delete")))

            request.url shouldBe "https://examplebucket.s3.amazonaws.com/a%20b?versionId=a%2Fb&delete="
            HttpRequest(Method.Post, target).url shouldBe "https://examplebucket.s3.amazonaws.com/a%20b"
            shouldThrow<IllegalArgumentException> { QueryParameter("") }
        }

        test("compare by method, target, query and headers") {
            val request = HttpRequest(Method.Get, target)

            request shouldBe HttpRequest(Method.Get, target)
            request.hashCode() shouldBe HttpRequest(Method.Get, target).hashCode()
            request shouldNotBe HttpRequest(Method.Put, target)
            request shouldNotBe HttpRequest(Method.Get, AwsExamples.virtual("b"))
            request shouldNotBe request.withQuery(listOf(QueryParameter("acl")))
            request shouldNotBe request.withHeaders(mapOf("range" to "bytes=0-1"))
            request shouldNotBe "GET"
            request.toString() shouldContain "GET examplebucket.s3.amazonaws.com"
        }
    }

    context("query parameters") {
        test("compare by name and value and show only their name") {
            val parameter = QueryParameter(name = VERSION_ID, value = HIDDEN_VERSION)

            parameter shouldBe QueryParameter(name = VERSION_ID, value = HIDDEN_VERSION)
            parameter.hashCode() shouldBe QueryParameter(name = VERSION_ID, value = HIDDEN_VERSION).hashCode()
            parameter shouldNotBe QueryParameter(name = VERSION_ID, value = "other")
            parameter shouldNotBe QueryParameter(name = "uploadId", value = HIDDEN_VERSION)
            parameter shouldNotBe VERSION_ID
            parameter.toString() shouldNotContain HIDDEN_VERSION
            Method.entries.map(Method::wireName) shouldBe listOf("GET", "PUT", "POST", "DELETE", "HEAD")
        }
    }
})

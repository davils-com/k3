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

package com.davils.k3.core.endpoint

import com.davils.k3.core.model.BucketName
import com.davils.k3.core.model.ObjectKey
import com.davils.k3.core.model.Region
import com.davils.konnect.core.port.Port
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import io.kotest.property.Arb
import io.kotest.property.arbitrary.string
import io.kotest.property.checkAll

private const val CUSTOM_PORT: Int = 9_000
private const val MAX_LENGTH: Int = 200
private const val STORAGE: String = "https://storage.example"

class EndpointTest : FunSpec({
    val bucket = BucketName.parse("photos")
    val key = ObjectKey.parse("2026/a b+c.jpg")

    context("reading an endpoint") {
        test("keeps scheme, host, port and base path") {
            val endpoint = Endpoint.parse("HTTP://LocalHost:9000/s3/")
            endpoint.scheme shouldBe Scheme.Http
            endpoint.host shouldBe "localhost"
            endpoint.port shouldBe Port(CUSTOM_PORT)
            endpoint.basePath shouldBe "/s3"
            endpoint.isSecure shouldBe false
            endpoint.isAws shouldBe false
            endpoint.toString() shouldBe "http://localhost:9000/s3"
        }

        test("drops the default port and reads IPv6 literals") {
            Endpoint.parse("$STORAGE:443").port shouldBe null
            Endpoint.parse("$STORAGE:443") shouldBe Endpoint.parse(STORAGE)
            Endpoint.parse(STORAGE).hashCode() shouldBe STORAGE.hashCode()
            Endpoint.parse("http://[::1]:9000").host shouldBe "[::1]"
            Endpoint.parse(STORAGE) shouldNotBe Endpoint.parse("http://storage.example")
        }

        test("refuses everything that is not a plain http or https URL with a host") {
            listOf(
                "",
                "storage.example",
                "ftp://storage.example",
                "https://",
                "https://user@storage.example",
                "https://storage.example?x=1",
                "https://storage.example#top",
                "https://storage.example:99999",
                "https://storage.example:abc",
                "https://[zz::1]",
                "https://st%6Frage.example",
                "https:/relative",
            ).forEach { url -> Endpoint.parseOrNull(url) shouldBe null }
            shouldThrow<IllegalArgumentException> { Endpoint.parse("ftp://x") }
        }

        test("of any text never throws") {
            checkAll(Arb.string(0..MAX_LENGTH)) { text ->
                Endpoint.parseOrNull("https://$text")?.isSecure shouldBe Endpoint.parseOrNull("https://$text")?.isSecure
            }
        }
    }

    context("AWS endpoints") {
        test("name the service, stack and region") {
            Endpoint.aws(Region.EuCentral1).toString() shouldBe "https://s3.eu-central-1.amazonaws.com"
            Endpoint.aws(Region.EuCentral1, isDualStack = true, isFips = true).host shouldBe
                "s3-fips.dualstack.eu-central-1.amazonaws.com"
            Endpoint.aws(Region.UsEast1, isAccelerated = true).host shouldBe "s3-accelerate.amazonaws.com"
            Endpoint.aws(Region.UsEast1).isAws shouldBe true
            shouldThrow<IllegalArgumentException> { Endpoint.aws(Region.UsEast1, isFips = true, isAccelerated = true) }
        }
    }

    context("targets") {
        test("are virtual-hosted on AWS and path-style elsewhere") {
            val aws = Endpoint.aws(Region.EuWest1)
            aws.target(bucket, key).url() shouldBe "https://photos.s3.eu-west-1.amazonaws.com/2026/a%20b%2Bc.jpg"
            aws.target(bucket, key, Addressing.PathStyle).url() shouldBe
                "https://s3.eu-west-1.amazonaws.com/photos/2026/a%20b%2Bc.jpg"
            aws.target(bucket).path shouldBe "/"
            aws.target().url(query = "x-id=ListBuckets") shouldBe "https://s3.eu-west-1.amazonaws.com/?x-id=ListBuckets"
        }

        test("stay path-style for addresses, localhost and dotted buckets") {
            val dotted = BucketName.parse("my.bucket")
            Endpoint.parse("http://localhost:9000").target(bucket, key, Addressing.VirtualHosted).authority shouldBe
                "localhost:9000"
            val address = Endpoint.parse("http://127.0.0.1")
            address.target(bucket, addressing = Addressing.VirtualHosted).path shouldBe "/photos"
            val literal = Endpoint.parse("http://[::1]")
            literal.target(bucket, addressing = Addressing.VirtualHosted).host shouldBe "[::1]"
            Endpoint.aws(Region.EuWest1).target(dotted).path shouldBe "/my.bucket"
            val based = Endpoint.parse("$STORAGE/base").target(bucket, key, Addressing.VirtualHosted)
            based.url() shouldBe "https://photos.storage.example/base/2026/a%20b%2Bc.jpg"
            Endpoint.parse(STORAGE).target(bucket).path shouldBe "/photos"
        }

        test("are equal by URL") {
            val endpoint = Endpoint.parse(STORAGE)
            endpoint.target(bucket) shouldBe endpoint.target(bucket)
            endpoint.target(bucket).hashCode() shouldBe endpoint.target(bucket).hashCode()
            endpoint.target(bucket) shouldNotBe endpoint.target()
            endpoint.target().toString() shouldBe "https://storage.example/"
        }
    }
})

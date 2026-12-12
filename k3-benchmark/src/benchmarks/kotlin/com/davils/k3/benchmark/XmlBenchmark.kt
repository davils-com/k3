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

package com.davils.k3.benchmark

import com.davils.k3.core.contract.listing.ObjectListing
import com.davils.k3.core.contract.listing.ObjectSummary
import com.davils.k3.core.model.BucketName
import com.davils.k3.core.model.ETag
import com.davils.k3.core.model.ObjectKey
import com.davils.k3.core.xml.S3Xml
import com.davils.kore.core.annotation.DavilsInternal
import com.davils.kxml.core.XmlParseResult
import com.davils.kxml.serialization.XmlDecoding
import kotlinx.benchmark.Benchmark
import kotlinx.benchmark.Scope
import kotlinx.benchmark.Setup
import kotlinx.benchmark.State
import kotlin.time.Instant

private const val ENTRIES: Int = 1_000
private const val SIZE: Long = 4_096

@State(Scope.Benchmark)
class XmlBenchmark {
    private val listing = ObjectListing(
        name = BucketName.parse("examplebucket"),
        keyCount = ENTRIES,
        isTruncated = false,
        contents = List(ENTRIES) { index ->
            ObjectSummary(
                key = ObjectKey.parse("racks/rack $index.yaml"),
                lastModified = Instant.fromEpochSeconds(index.toLong()),
                eTag = ETag.parse("\"etag-$index\""),
                size = SIZE,
            )
        },
    )
    private var document: String = ""

    @Setup
    fun prepare() {
        document = encode()
        check(decode() == listing) { "The listing does not decode to what was encoded" }
    }

    @Benchmark
    fun encode(): String = S3Xml.format.encodeToString(ObjectListing.serializer(), listing)

    @Benchmark
    fun decode(): ObjectListing {
        val parsed = S3Xml.format.configuration.xml
            .parse(document)
        val document = checkNotNull((parsed as? XmlParseResult.Parsed)?.document) { "The listing parses" }
        val root = document.root
        val decoded = S3Xml.format.decodeOrFailure(ObjectListing.serializer(), root)
        return checkNotNull((decoded as? XmlDecoding.Decoded)?.value) { "The listing decodes" }
    }
}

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

package com.davils.k3.auth.fixture

import com.davils.k3.auth.credentials.Credentials
import com.davils.k3.core.endpoint.Addressing
import com.davils.k3.core.endpoint.Endpoint
import com.davils.k3.core.endpoint.Target
import com.davils.k3.core.model.BucketName
import com.davils.k3.core.model.ObjectKey
import com.davils.krypt.core.SecretText
import io.kotest.matchers.nulls.shouldNotBeNull
import kotlinx.io.bytestring.ByteString
import kotlin.time.Instant

internal object AwsExamples {
    const val ACCESS_KEY: String = "AKIAIOSFODNN7EXAMPLE"

    const val EXAMPLE_KEY: String = "wJalrXUtnFEMI/K7MDENG/bPxRfiCYEXAMPLEKEY"

    const val BUCKET: String = "examplebucket"

    val moment: Instant = Instant.parse("2013-05-24T00:00:00Z")

    val credentials: Credentials = credentialsOf()

    private val aws: Endpoint = Endpoint.parse("https://s3.amazonaws.com")

    fun credentialsOf(
        accessKeyId: String = ACCESS_KEY,
        secret: String = EXAMPLE_KEY,
        session: String? = null,
        expiration: Instant? = null,
    ): Credentials {
        val credentials = Credentials.ofOrNull(
            accessKeyId = accessKeyId,
            secretAccessKey = SecretText.of(secret),
            sessionToken = session?.let(SecretText::of),
            expiration = expiration,
        )
        return credentials.shouldNotBeNull()
    }

    fun virtual(key: String? = null, bucket: String = BUCKET): Target = aws.target(
        bucket = BucketName.parse(bucket),
        key = key?.let(ObjectKey::parse),
        addressing = Addressing.VirtualHosted,
    )

    fun pathStyle(key: String): Target = aws.target(
        bucket = BucketName.parse(BUCKET),
        key = ObjectKey.parse(key),
        addressing = Addressing.PathStyle,
    )
}

internal fun ByteString.text(): String = toByteArray().decodeToString()

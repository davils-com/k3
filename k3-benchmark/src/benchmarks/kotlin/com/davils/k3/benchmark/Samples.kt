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
package com.davils.k3.benchmark

import com.davils.k3.auth.credentials.Credentials
import com.davils.k3.core.endpoint.Addressing
import com.davils.k3.core.endpoint.Endpoint
import com.davils.k3.core.endpoint.Target
import com.davils.k3.core.model.BucketName
import com.davils.k3.core.model.ObjectKey
import com.davils.krypt.core.SecretText
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.future.future
import kotlinx.io.bytestring.ByteString
import kotlin.time.Instant

private const val BYTE_RANGE: Int = 251

internal object Samples {
    private val scope = CoroutineScope(SupervisorJob())

    val moment: Instant = Instant.parse("2026-12-12T00:00:00Z")

    val credentials: Credentials = checkNotNull(
        Credentials.ofOrNull(
            accessKeyId = "AKIAIOSFODNN7EXAMPLE",
            secretAccessKey = SecretText.of("wJalrXUtnFEMI/K7MDENG/bPxRfiCYEXAMPLEKEY"),
        ),
    ) { "The example credentials are valid" }

    val target: Target = Endpoint.parse("https://s3.amazonaws.com").target(
        bucket = BucketName.parse("examplebucket"),
        key = ObjectKey.parse("racks/rack 1.yaml"),
        addressing = Addressing.VirtualHosted,
    )

    fun <T> inline(block: suspend CoroutineScope.() -> T): T =
        scope.future(start = CoroutineStart.UNDISPATCHED, block = block).join()

    fun bytesOf(size: Int): ByteString = ByteString(ByteArray(size) { index -> (index % BYTE_RANGE).toByte() })
}

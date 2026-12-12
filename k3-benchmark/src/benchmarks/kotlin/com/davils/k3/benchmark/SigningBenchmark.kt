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

import com.davils.k3.auth.request.HttpRequest
import com.davils.k3.auth.request.Method
import com.davils.k3.auth.signing.Payload
import com.davils.k3.auth.signing.PresignedRequest
import com.davils.k3.auth.signing.SigV4
import com.davils.k3.auth.signing.SignedRequest
import com.davils.k3.core.model.Region
import kotlinx.benchmark.Benchmark
import kotlinx.benchmark.Scope
import kotlinx.benchmark.State
import kotlin.time.Duration.Companion.minutes

@State(Scope.Benchmark)
class SigningBenchmark {
    private val signer = SigV4(Region.UsEast1)
    private val request = HttpRequest(
        method = Method.Get,
        target = Samples.target,
        headers = mapOf("Range" to "bytes=0-9", "x-amz-checksum-mode" to "ENABLED"),
    )

    @Benchmark
    fun header(): SignedRequest = Samples.inline {
        signer.sign(
            request = request,
            credentials = Samples.credentials,
            at = Samples.moment,
            payload = Payload.Hashed.Empty,
        )
    }

    @Benchmark
    fun presign(): PresignedRequest = Samples.inline {
        signer.presign(
            request = request,
            credentials = Samples.credentials,
            at = Samples.moment,
            expiresIn = 15.minutes,
        )
    }
}

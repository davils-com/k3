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

package com.davils.k3.client.internal.settings

import com.davils.k3.client.internal.engine.Documents
import com.davils.k3.client.internal.execution.Answer
import com.davils.k3.core.contract.policy.BucketPolicy
import com.davils.k3.core.contract.policy.PolicyJson
import com.davils.k3.core.failure.Failure
import com.davils.kore.core.annotation.DavilsInternal
import com.davils.kore.core.outcome.Outcome
import kotlinx.io.bytestring.ByteString
import kotlinx.io.bytestring.decodeToString
import kotlinx.io.bytestring.encodeToByteString

internal object PolicyDocument : DocumentCodec<BucketPolicy> {
    private const val UNREADABLE: String = "the bucket policy is no policy document"

    override val mediaType: String get() = Documents.JSON

    override fun encode(value: BucketPolicy): ByteString = PolicyJson.encode(value).encodeToByteString()

    override fun decode(answer: Answer): Outcome<BucketPolicy, Failure> {
        val policy = PolicyJson.decodeOrNull(answer.content.decodeToString())
        return policy?.let { found -> Outcome.Success(found) } ?: Outcome.Failure(Failure.Malformed(UNREADABLE))
    }

    override fun toString(): String = "PolicyDocument"
}

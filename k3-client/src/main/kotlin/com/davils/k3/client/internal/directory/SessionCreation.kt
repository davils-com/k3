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

package com.davils.k3.client.internal.directory

import com.davils.k3.auth.request.Method
import com.davils.k3.auth.request.QueryParameter
import com.davils.k3.client.bucket.Session
import com.davils.k3.client.bucket.SessionMode
import com.davils.k3.client.internal.execution.Answer
import com.davils.k3.client.internal.execution.Codec
import com.davils.k3.client.internal.execution.Request
import com.davils.k3.client.internal.execution.Safety
import com.davils.k3.core.contract.session.SessionResult
import com.davils.k3.core.failure.Failure
import com.davils.k3.core.model.BucketName
import com.davils.kore.core.outcome.Outcome
import com.davils.kore.core.outcome.map
import com.davils.krypt.core.SecretText

internal object SessionCreation {
    fun requestOf(bucket: BucketName, mode: SessionMode): Request = Request(
        operation = Directories.CREATE_SESSION,
        method = Method.Get,
        safety = Safety.ReadOnly,
        bucket = bucket,
        query = listOf(QueryParameter("session")),
        headers = mapOf("x-amz-create-session-mode" to mode.wireName),
    )

    fun sessionOf(answer: Answer): Outcome<Session, Failure> =
        Codec.decode(SessionResult.serializer(), answer).map { result ->
            val credentials = result.credentials
            Session(
                accessKeyId = credentials.accessKeyId,
                secretAccessKey = SecretText.of(credentials.secretAccessKey),
                token = SecretText.of(credentials.sessionToken),
                expiration = credentials.expiration,
            )
        }
}

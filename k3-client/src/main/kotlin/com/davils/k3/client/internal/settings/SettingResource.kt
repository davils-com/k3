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

package com.davils.k3.client.internal.settings

import com.davils.k3.auth.request.Method
import com.davils.k3.auth.request.QueryParameter
import com.davils.k3.client.internal.engine.Documents
import com.davils.k3.client.internal.execution.Executor
import com.davils.k3.client.internal.execution.Request
import com.davils.k3.client.internal.execution.Safety
import com.davils.k3.core.failure.Failure
import com.davils.k3.core.model.BucketName
import com.davils.kore.core.outcome.Outcome

internal class SettingResource(
    private val bucket: BucketName,
    private val executor: Executor,
    private val resource: String,
    private val name: String,
) {
    fun request(verb: String, method: Method, query: List<QueryParameter> = emptyList()): Request = Request(
        operation = "${verb}Bucket$name",
        method = method,
        safety = safeties.getValue(method),
        bucket = bucket,
        query = listOf(QueryParameter(resource)) + query,
    )

    suspend fun <T> read(request: Request, codec: DocumentCodec<T>): Outcome<T, Failure> =
        executor.run(request, codec::decode)

    suspend fun <T> write(
        request: Request,
        codec: DocumentCodec<T>,
        value: T,
        headers: Map<String, String> = emptyMap(),
    ): Outcome<Unit, Failure> {
        val document = Documents.of(codec.encode(value), codec.mediaType)
        return remove(request.copy(headers = document.headers + headers, content = document.content))
    }

    suspend fun remove(request: Request): Outcome<Unit, Failure> = executor.run(request) { Outcome.Success(Unit) }

    override fun toString(): String = "SettingResource(${bucket.value}?$resource)"

    private companion object {
        val safeties: Map<Method, Safety> = mapOf(
            Method.Get to Safety.ReadOnly,
            Method.Put to Safety.Idempotent,
            Method.Delete to Safety.Idempotent,
            Method.Post to Safety.Unsafe,
        )
    }
}

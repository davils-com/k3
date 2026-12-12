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

package com.davils.k3.client.internal.engine

import com.davils.k3.auth.request.Method
import com.davils.k3.client.internal.execution.Executor
import com.davils.k3.client.internal.execution.Request
import com.davils.k3.client.internal.execution.Safety
import com.davils.k3.core.failure.Failure
import com.davils.k3.core.model.BucketName
import com.davils.k3.core.model.ObjectKey
import com.davils.k3.core.model.VersionId
import com.davils.kore.core.outcome.Outcome
import kotlinx.serialization.DeserializationStrategy
import kotlinx.serialization.SerializationStrategy

internal class SubResource(
    private val bucket: BucketName,
    private val executor: Executor,
    private val resource: String,
    private val name: String,
) {
    suspend fun <T> read(
        key: ObjectKey,
        versionId: VersionId?,
        deserializer: DeserializationStrategy<T>,
    ): Outcome<T, Failure> = executor.decoded(requestOf(Method.Get, key, versionId), deserializer)

    suspend fun <T> write(
        key: ObjectKey,
        versionId: VersionId?,
        document: Pair<SerializationStrategy<T>, T>,
        headers: Map<String, String> = emptyMap(),
    ): Outcome<Unit, Failure> {
        val written = Documents.xml(document.first, document.second)
        val request = requestOf(Method.Put, key, versionId)
        return done(request.copy(headers = written.headers + headers, content = written.content))
    }

    suspend fun put(key: ObjectKey, versionId: VersionId?, headers: Map<String, String>): Outcome<Unit, Failure> =
        done(requestOf(Method.Put, key, versionId).copy(headers = headers))

    suspend fun delete(key: ObjectKey, versionId: VersionId?): Outcome<Unit, Failure> =
        done(requestOf(Method.Delete, key, versionId))

    override fun toString(): String = "SubResource($resource)"

    private suspend fun done(request: Request): Outcome<Unit, Failure> = executor.run(request) { Outcome.Success(Unit) }

    private fun requestOf(method: Method, key: ObjectKey, versionId: VersionId?): Request = Request(
        operation = verbs.getValue(method) + "Object" + name,
        method = method,
        safety = Safety.ReadOnly.takeIf { method == Method.Get } ?: Safety.Idempotent,
        bucket = bucket,
        key = key,
        query = Queries.of(resource, versionId),
    )

    private companion object {
        val verbs: Map<Method, String> = mapOf(Method.Get to "Get", Method.Put to "Put", Method.Delete to "Delete")
    }
}

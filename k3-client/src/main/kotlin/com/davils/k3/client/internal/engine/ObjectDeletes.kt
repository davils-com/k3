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
import com.davils.k3.auth.request.QueryParameter
import com.davils.k3.client.internal.execution.Codec
import com.davils.k3.client.internal.execution.Content
import com.davils.k3.client.internal.execution.Executor
import com.davils.k3.client.internal.execution.Request
import com.davils.k3.client.internal.execution.Safety
import com.davils.k3.client.objects.DeleteOptions
import com.davils.k3.client.objects.Deletion
import com.davils.k3.core.checksum.ContentMd5
import com.davils.k3.core.contract.delete.DeleteRequest
import com.davils.k3.core.contract.delete.DeleteResult
import com.davils.k3.core.contract.delete.ObjectIdentifier
import com.davils.k3.core.failure.Failure
import com.davils.k3.core.model.BucketName
import com.davils.k3.core.model.ObjectKey
import com.davils.kore.core.outcome.Outcome

private const val MAX_OBJECTS: Int = 1_000
private const val BYPASS: String = "x-amz-bypass-governance-retention"
private const val DELETE_MARKER: String = "x-amz-delete-marker"
private const val TRUE: String = "true"
private const val XML: String = "application/xml"

internal class ObjectDeletes(private val bucket: BucketName, private val executor: Executor) {
    suspend fun delete(key: ObjectKey, options: DeleteOptions): Outcome<Deletion, Failure> {
        val request = Request(
            operation = "DeleteObject",
            method = Method.Delete,
            safety = Safety.Idempotent,
            bucket = bucket,
            key = key,
            query = listOfNotNull(
                options.versionId?.let { found -> QueryParameter(name = Headers.VERSION_ID, value = found.value) },
            ),
            headers = Headers.optional(
                "if-match" to options.ifMatch?.quoted,
                BYPASS to TRUE.takeIf { options.isGovernanceBypassed },
            ),
        )
        return executor.run(request) { answer ->
            Outcome.Success(Deletion(HeadReader.versionOf(answer), answer.header(DELETE_MARKER) == TRUE))
        }
    }

    suspend fun deleteAll(objects: List<ObjectIdentifier>, isQuiet: Boolean): Outcome<DeleteResult, Failure> {
        if (objects.size !in 1..MAX_OBJECTS) {
            return Outcome.Failure(Failure.Refused("a delete names 1 to $MAX_OBJECTS objects"))
        }
        val document = Codec.encode(DeleteRequest.serializer(), DeleteRequest(objects, isQuiet.takeIf { it }))
        val request = Request(
            operation = "DeleteObjects",
            method = Method.Post,
            safety = Safety.Idempotent,
            bucket = bucket,
            query = listOf(QueryParameter("delete")),
            headers = mapOf(ContentMd5.HEADER to ContentMd5.of(document)),
            content = Content.Bytes(document, XML),
        )
        return executor.decoded(request, DeleteResult.serializer())
    }
}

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
import com.davils.k3.client.internal.execution.Answer
import com.davils.k3.client.internal.execution.Executor
import com.davils.k3.client.internal.execution.Request
import com.davils.k3.client.internal.execution.Safety
import com.davils.k3.client.objects.GetOptions
import com.davils.k3.client.objects.ObjectHead
import com.davils.k3.client.objects.StoredObject
import com.davils.k3.core.checksum.Checksum
import com.davils.k3.core.checksum.checksum
import com.davils.k3.core.failure.Failure
import com.davils.k3.core.model.BucketName
import com.davils.k3.core.model.ObjectKey
import com.davils.kore.core.outcome.Outcome
import kotlinx.coroutines.flow.Flow
import kotlinx.io.bytestring.ByteString

private const val CHECKSUM_MODE: String = "x-amz-checksum-mode"
private const val ENABLED: String = "ENABLED"
private const val RANGE: String = "range"
private const val PART_NUMBER: String = "partNumber"
private const val FULL: Int = 200

internal class ObjectReads(private val bucket: BucketName, private val executor: Executor) {
    suspend fun get(key: ObjectKey, options: GetOptions): Outcome<StoredObject, Failure> = executor.run(
        request(operation = "GetObject", method = Method.Get, key = key, options = options),
    ) { answer -> stored(key, answer, options) }

    suspend fun <T> read(
        key: ObjectKey,
        options: GetOptions,
        consume: suspend (ObjectHead, Flow<ByteString>) -> T,
    ): Outcome<T, Failure> = executor.streamed(
        request = request(operation = "GetObject", method = Method.Get, key = key, options = options),
        isVerified = options.isChecksumVerified,
    ) { answer, chunks -> consume(HeadReader.of(key, answer), chunks) }

    suspend fun head(key: ObjectKey, options: GetOptions): Outcome<ObjectHead, Failure> =
        executor.run(request(operation = "HeadObject", method = Method.Head, key = key, options = options)) { answer ->
            Outcome.Success(HeadReader.of(key, answer))
        }

    private fun request(operation: String, method: Method, key: ObjectKey, options: GetOptions): Request {
        val range = options.range?.let { found -> "bytes=${found.first}-${found.last}" }
        val headers = Headers.conditions(options.conditions) +
            Headers.customer(options.customerKey, isCopySource = false) +
            Headers.optional(RANGE to range, CHECKSUM_MODE to ENABLED.takeIf { options.isChecksumVerified })
        val query = listOfNotNull(
            options.versionId?.let { found -> QueryParameter(name = Headers.VERSION_ID, value = found.value) },
            options.partNumber?.let { found -> QueryParameter(name = PART_NUMBER, value = found.value.toString()) },
        )
        return Request(
            operation = operation,
            method = method,
            safety = Safety.ReadOnly,
            bucket = bucket,
            key = key,
            query = query,
            headers = headers,
        )
    }

    private fun stored(key: ObjectKey, answer: Answer, options: GetOptions): Outcome<StoredObject, Failure> {
        val head = HeadReader.of(key, answer)
        val full = head.checksums.firstOrNull { checksum -> checksum.isFullObject }
        val expected = full?.takeIf { answer.status == FULL && options.isChecksumVerified }
        val mismatch = expected?.let { found -> mismatchOf(found, answer.content) }
        return mismatch?.let { found -> Outcome.Failure(found) } ?: Outcome.Success(StoredObject(head, answer.content))
    }

    private fun mismatchOf(expected: Checksum, content: ByteString): Failure.ChecksumMismatch? {
        val actual = expected.algorithm.checksum(content)
        val mismatch = Failure.ChecksumMismatch(expected.algorithm, expected = expected.value, actual = actual.value)
        return mismatch.takeIf { actual.value != expected.value }
    }
}

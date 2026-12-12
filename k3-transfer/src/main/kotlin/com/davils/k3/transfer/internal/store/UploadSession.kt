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

package com.davils.k3.transfer.internal.store

import com.davils.k3.client.objects.CopySource
import com.davils.k3.client.objects.PutResult
import com.davils.k3.client.uploads.UploadedPart
import com.davils.k3.core.checksum.ChecksumAlgorithm
import com.davils.k3.core.contract.multipart.PartSummary
import com.davils.k3.core.failure.Failure
import com.davils.k3.core.model.PartNumber
import com.davils.k3.core.model.UploadId
import com.davils.kore.core.outcome.Outcome
import kotlinx.coroutines.flow.Flow
import kotlinx.io.bytestring.ByteString

internal interface UploadSession {
    val uploadId: UploadId

    val checksum: ChecksumAlgorithm

    suspend fun upload(number: PartNumber, bytes: ByteString): Outcome<UploadedPart, Failure>

    suspend fun copy(number: PartNumber, source: CopySource, range: LongRange): Outcome<UploadedPart, Failure>

    suspend fun complete(parts: List<UploadedPart>): Outcome<PutResult, Failure>

    suspend fun abort(): Outcome<Unit, Failure>

    fun parts(): Flow<Outcome<PartSummary, Failure>>
}

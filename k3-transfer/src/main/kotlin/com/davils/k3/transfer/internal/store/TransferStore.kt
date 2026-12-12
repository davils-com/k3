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
import com.davils.k3.client.objects.ListEntry
import com.davils.k3.client.objects.ObjectHead
import com.davils.k3.client.objects.PutResult
import com.davils.k3.core.encryption.Encryption
import com.davils.k3.core.failure.Failure
import com.davils.k3.core.model.BucketName
import com.davils.k3.core.model.ObjectKey
import com.davils.k3.core.model.UploadId
import com.davils.k3.core.model.VersionId
import com.davils.kore.core.outcome.Outcome
import kotlinx.coroutines.flow.Flow
import kotlinx.io.bytestring.ByteString

internal interface TransferStore {
    suspend fun head(
        bucket: BucketName,
        key: ObjectKey,
        versionId: VersionId?,
        customerKey: Encryption.CustomerKey?,
    ): Outcome<ObjectHead, Failure>

    suspend fun read(request: PieceRequest): Outcome<FetchedPiece, Failure>

    suspend fun put(target: UploadTarget, bytes: ByteString): Outcome<PutResult, Failure>

    suspend fun copy(target: UploadTarget, source: CopySource): Outcome<PutResult, Failure>

    suspend fun start(target: UploadTarget): Outcome<UploadSession, Failure>

    fun resume(target: UploadTarget, uploadId: UploadId): UploadSession

    fun list(bucket: BucketName, prefix: String): Flow<Outcome<ListEntry, Failure>>
}

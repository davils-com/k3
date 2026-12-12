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

import com.davils.k3.client.objects.Body
import com.davils.k3.client.objects.CopySource
import com.davils.k3.client.objects.PutResult
import com.davils.k3.client.uploads.Upload
import com.davils.k3.client.uploads.UploadedPart
import com.davils.k3.core.checksum.ChecksumAlgorithm
import com.davils.k3.core.contract.multipart.PartSummary
import com.davils.k3.core.failure.Failure
import com.davils.k3.core.model.PartNumber
import com.davils.k3.core.model.UploadId
import com.davils.kore.core.outcome.Outcome
import com.davils.kore.core.outcome.map
import kotlinx.coroutines.flow.Flow
import kotlinx.io.bytestring.ByteString

internal class ClientSession(private val upload: Upload) : UploadSession {
    override val uploadId: UploadId get() = upload.uploadId

    override val checksum: ChecksumAlgorithm get() = upload.checksum

    override suspend fun upload(number: PartNumber, bytes: ByteString): Outcome<UploadedPart, Failure> =
        upload.uploadPart(number, Body.Bytes(bytes))

    override suspend fun copy(
        number: PartNumber,
        source: CopySource,
        range: LongRange,
    ): Outcome<UploadedPart, Failure> = upload.copyPart(number, source, range)

    override suspend fun complete(parts: List<UploadedPart>): Outcome<PutResult, Failure> =
        upload.complete(parts).map { completed ->
            val checksum = ChecksumFields.of(
                algorithm = checksum,
                crc32 = completed.checksumCrc32,
                crc32c = completed.checksumCrc32c,
                crc64Nvme = completed.checksumCrc64Nvme,
                sha1 = completed.checksumSha1,
                sha256 = completed.checksumSha256,
            )
            PutResult(eTag = completed.eTag, versionId = null, checksum = checksum)
        }

    override suspend fun abort(): Outcome<Unit, Failure> = upload.abort()

    override fun parts(): Flow<Outcome<PartSummary, Failure>> = upload.parts()
}

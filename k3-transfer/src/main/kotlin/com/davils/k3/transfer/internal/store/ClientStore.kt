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

import com.davils.k3.client.Client
import com.davils.k3.client.objects.Body
import com.davils.k3.client.objects.Conditions
import com.davils.k3.client.objects.CopyOptions
import com.davils.k3.client.objects.CopySource
import com.davils.k3.client.objects.GetOptions
import com.davils.k3.client.objects.ListEntry
import com.davils.k3.client.objects.ListOptions
import com.davils.k3.client.objects.ObjectHead
import com.davils.k3.client.objects.Objects
import com.davils.k3.client.objects.PutOptions
import com.davils.k3.client.objects.PutResult
import com.davils.k3.client.uploads.UploadOptions
import com.davils.k3.core.encryption.Encryption
import com.davils.k3.core.failure.Failure
import com.davils.k3.core.model.BucketName
import com.davils.k3.core.model.Metadata
import com.davils.k3.core.model.ObjectKey
import com.davils.k3.core.model.UploadId
import com.davils.k3.core.model.VersionId
import com.davils.k3.transfer.internal.engine.Chunks
import com.davils.kore.core.outcome.Outcome
import com.davils.kore.core.outcome.map
import kotlinx.coroutines.flow.Flow
import kotlinx.io.bytestring.ByteString

internal class ClientStore(private val client: Client) : TransferStore {
    override suspend fun head(
        bucket: BucketName,
        key: ObjectKey,
        versionId: VersionId?,
        customerKey: Encryption.CustomerKey?,
    ): Outcome<ObjectHead, Failure> =
        objectsOf(bucket).head(key, GetOptions(versionId = versionId, customerKey = customerKey))

    override suspend fun read(request: PieceRequest): Outcome<FetchedPiece, Failure> {
        val options = GetOptions(
            versionId = request.versionId,
            range = (request.piece as? Piece.Range)?.range,
            partNumber = (request.piece as? Piece.Part)?.number,
            conditions = Conditions(ifMatch = request.eTag),
            customerKey = request.customerKey,
        )
        return objectsOf(request.bucket).read(request.key, options) { head, chunks ->
            FetchedPiece(head.checksums, Chunks.joined(chunks, request.limit))
        }
    }

    override suspend fun put(target: UploadTarget, bytes: ByteString): Outcome<PutResult, Failure> {
        val body = Body.Bytes(bytes, target.options.mediaType)
        return objectsOf(target.bucket).put(target.key, body, putOptionsOf(target.options))
    }

    override suspend fun copy(target: UploadTarget, source: CopySource): Outcome<PutResult, Failure> {
        val options = target.options
        val copyOptions = CopyOptions(
            metadata = options.metadata.takeUnless { found -> found == Metadata.None },
            tags = options.tags.takeIf { found -> found.isNotEmpty() },
            storageClass = options.storageClass,
            encryption = options.encryption,
            checksum = options.checksum,
            lock = options.lock,
        )
        val copied = objectsOf(target.bucket).copy(target.key, source, copyOptions)
        return copied.map { result ->
            val checksum = ChecksumFields.of(
                algorithm = options.checksum,
                crc32 = result.checksumCrc32,
                crc32c = result.checksumCrc32c,
                crc64Nvme = result.checksumCrc64Nvme,
                sha1 = result.checksumSha1,
                sha256 = result.checksumSha256,
            )
            PutResult(eTag = result.eTag, versionId = null, checksum = checksum)
        }
    }

    override suspend fun start(target: UploadTarget): Outcome<UploadSession, Failure> {
        val uploads = client.bucket(target.bucket).uploads
        return uploads.start(target.key, target.options).map(::ClientSession)
    }

    override fun resume(target: UploadTarget, uploadId: UploadId): UploadSession {
        val uploads = client.bucket(target.bucket).uploads
        val upload = uploads.resume(
            key = target.key,
            uploadId = uploadId,
            checksum = target.options.checksum,
            customerKey = target.options.encryption as? Encryption.CustomerKey,
        )
        return ClientSession(upload)
    }

    override fun list(bucket: BucketName, prefix: String): Flow<Outcome<ListEntry, Failure>> =
        objectsOf(bucket).list(ListOptions(prefix = prefix.ifEmpty { null }))

    private fun objectsOf(bucket: BucketName): Objects = client.bucket(bucket).objects

    private fun putOptionsOf(options: UploadOptions): PutOptions = PutOptions(
        metadata = options.metadata,
        tags = options.tags,
        storageClass = options.storageClass,
        encryption = options.encryption,
        checksum = options.checksum,
        cacheControl = options.cacheControl,
        contentDisposition = options.contentDisposition,
        contentEncoding = options.contentEncoding,
        contentLanguage = options.contentLanguage,
        lock = options.lock,
    )
}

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

package com.davils.k3.transfer.internal.checkpoint

import com.davils.k3.core.model.BucketName
import com.davils.k3.core.model.ObjectKey
import com.davils.k3.transfer.checkpoint.Checkpoint
import com.davils.k3.transfer.checkpoint.CheckpointStore
import com.davils.katalog.core.FileSystem
import com.davils.katalog.core.file.FileResult
import com.davils.katalog.core.path.Path
import com.davils.krypt.core.algorithm.DigestAlgorithm
import com.davils.krypt.core.encoding.Hex
import com.davils.krypt.primitive.Crypto
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.toList
import kotlinx.io.Buffer
import kotlinx.io.bytestring.ByteString
import kotlinx.io.bytestring.encodeToByteString
import kotlinx.io.readByteString
import kotlinx.io.write

private const val MAX_BYTES: Long = 64L * 1024
private const val EXTENSION: String = ".json"

internal class FileCheckpoints(private val fileSystem: FileSystem, private val directory: Path) : CheckpointStore {
    private val crypto: Crypto = Crypto()

    override suspend fun load(bucket: BucketName, key: ObjectKey): Checkpoint? {
        val bytes = readOrNull(pathOf(bucket, key))
        val checkpoint = bytes?.let(CheckpointDocuments::decodeOrNull)
        return checkpoint?.takeIf { found -> found.bucket == bucket && found.key == key }
    }

    override suspend fun save(checkpoint: Checkpoint): Boolean {
        val path = pathOf(checkpoint.bucket, checkpoint.key)
        return fileSystem.write(path, flowOf(CheckpointDocuments.encode(checkpoint))) is FileResult.Success
    }

    override suspend fun remove(bucket: BucketName, key: ObjectKey): Boolean {
        val path = pathOf(bucket, key)
        val isDeleted = fileSystem.delete(path) is FileResult.Success
        return isDeleted || fileSystem.stat(path) is FileResult.Failure
    }

    override fun toString(): String = "CheckpointStore(file)"

    private suspend fun readOrNull(path: Path): ByteString? {
        val chunks = fileSystem.read(path, length = MAX_BYTES + 1).toList()
        val isReadable = chunks.all { chunk -> chunk is FileResult.Success }
        val values = chunks.mapNotNull { chunk -> (chunk as? FileResult.Success)?.value }
        val joined = Buffer().use { buffer ->
            values.forEach { value -> buffer.write(value) }
            buffer.readByteString()
        }
        return joined.takeIf { isReadable && joined.size <= MAX_BYTES }
    }

    private suspend fun pathOf(bucket: BucketName, key: ObjectKey): Path {
        val name = "${bucket.value}/${key.value}".encodeToByteString()
        val digest = crypto.digests.digest(name, DigestAlgorithm.Sha256)
        return directory.child(Hex.encode(digest) + EXTENSION)
    }
}

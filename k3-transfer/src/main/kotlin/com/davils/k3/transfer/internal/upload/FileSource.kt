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

package com.davils.k3.transfer.internal.upload

import com.davils.k3.core.failure.Failure
import com.davils.k3.transfer.internal.engine.Chunks
import com.davils.k3.transfer.internal.engine.Fault
import com.davils.k3.transfer.internal.engine.length
import com.davils.katalog.core.FileSystem
import com.davils.katalog.core.file.FileResult
import com.davils.katalog.core.path.Path
import kotlinx.coroutines.flow.map
import kotlinx.io.bytestring.ByteString

private const val NO_FILE: String = "the source is no readable file"
private const val CHANGED: String = "the source file changed while it was read"

internal class FileSource(private val fileSystem: FileSystem, private val path: Path) : SizedSource {
    override suspend fun size(): Long {
        val attributes = (fileSystem.stat(path) as? FileResult.Success)?.value
        val file = attributes?.takeIf { found -> found.isFile } ?: throw Fault(Failure.Storage(NO_FILE))
        return file.size
    }

    override suspend fun read(range: LongRange): ByteString {
        val length = range.length
        val chunks = fileSystem.read(path, offset = range.first, length = length).map(::valueOf)
        val bytes = Chunks.joined(chunks, length)
        if (bytes.size.toLong() != length) throw Fault(Failure.Storage(CHANGED))
        return bytes
    }

    private fun valueOf(chunk: FileResult<ByteString>): ByteString =
        (chunk as? FileResult.Success)?.value ?: throw Fault(Failure.Storage(NO_FILE))
}

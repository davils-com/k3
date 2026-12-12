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

package com.davils.k3.transfer.internal.download

import com.davils.k3.core.failure.Failure
import com.davils.k3.transfer.internal.engine.Fault
import com.davils.katalog.core.FileSystem
import com.davils.katalog.core.file.FileResult
import com.davils.katalog.core.path.Path
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.io.bytestring.ByteString

private const val UNWRITABLE: String = "the file system cannot write the target"

internal object FileWrites {
    suspend fun written(fileSystem: FileSystem, path: Path, chunks: Flow<ByteString>) {
        var fault: Fault? = null
        val recorded = chunks.catch { cause ->
            if (cause is Fault) fault = cause
            throw cause
        }
        val result = fileSystem.write(path, recorded)
        val failed = fault ?: Fault(Failure.Storage(UNWRITABLE)).takeIf { result is FileResult.Failure }
        failed?.let { found -> throw found }
    }
}

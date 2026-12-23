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

package com.davils.k3.transfer.fixture

import com.davils.k3.core.model.BucketName
import com.davils.k3.core.model.ObjectKey
import com.davils.k3.transfer.Transfer
import com.davils.k3.transfer.TransferBuilder
import com.davils.k3.transfer.internal.engine.PartGuard
import com.davils.katalog.core.FileSystem
import com.davils.katalog.core.FileSystemBuilder
import com.davils.katalog.core.fileSystem
import com.davils.katalog.core.memory.memory
import com.davils.katalog.core.path.Path
import com.davils.katalog.core.path.Scheme
import com.davils.kontinuity.core.Environment
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.withContext
import kotlinx.io.bytestring.ByteString

internal val MEMORY: Scheme = Scheme.of("memory")
internal val bucket: BucketName = BucketName.parse("photos")
internal val key: ObjectKey = ObjectKey.parse("big.bin")
internal const val MIB: Int = 1024 * 1024
internal const val SMALL: Int = 10
internal const val TWO_PARTS: Int = 6 * MIB
internal const val THREE_PARTS: Int = 11 * MIB
internal const val PARTS_OF_LARGE: Int = 3
internal const val CHUNKS_OF_LARGE: Int = 11

internal fun supervised(): CoroutineScope = CoroutineScope(SupervisorJob())

internal fun memory(text: String): Path = Path.parse("memory://$text")

private const val BYTE_RANGE: Int = 251
private const val SEED: Int = 7

internal fun bytesOf(size: Int, seed: Int = SEED): ByteString =
    ByteString(ByteArray(size) { index -> (index * seed % BYTE_RANGE).toByte() })

internal fun transferOf(store: FakeStore, scope: CoroutineScope, configure: TransferBuilder.() -> Unit = {}): Transfer {
    val builder = TransferBuilder()
    builder.configure()
    val configuration = builder.build()
    return Transfer(
        store = store,
        scope = scope,
        configuration = configuration,
        guard = PartGuard(name = "test", configuration = configuration, environment = Environment.Default),
        name = "test.transfer",
    )
}

internal fun TransferBuilder.parted() {
    partSize = TransferBuilder.MINIMUM_PART_SIZE
    multipartThreshold = TransferBuilder.MINIMUM_PART_SIZE
}

internal suspend fun usingFiles(
    block: FileSystemBuilder.() -> Unit = { mount(MEMORY) { memory() } },
    test: suspend (FileSystem) -> Unit,
) {
    val files = fileSystem(CoroutineScope(currentCoroutineContext())) { block() }
    try {
        test(files)
    } finally {
        withContext(NonCancellable) { files.close() }
    }
}

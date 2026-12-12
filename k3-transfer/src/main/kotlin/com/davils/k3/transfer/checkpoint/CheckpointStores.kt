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

package com.davils.k3.transfer.checkpoint

import com.davils.k3.transfer.internal.checkpoint.FileCheckpoints
import com.davils.k3.transfer.internal.checkpoint.MemoryCheckpoints
import com.davils.katalog.core.FileSystem
import com.davils.katalog.core.path.Path

/**
 * A store that keeps checkpoints in memory, for uploads that resume within the same process.
 *
 * @return the store.
 * @since 1.0.0
 */
public fun memoryCheckpoints(): CheckpointStore = MemoryCheckpoints()

/**
 * A store that keeps each checkpoint as a small JSON file in [directory] of [fileSystem], named after the SHA-256 of
 * its bucket and key.
 *
 * A file that is too large, cannot be parsed or names another bucket or key is treated as no checkpoint.
 *
 * @param fileSystem the file system.
 * @param directory the directory of the checkpoints.
 * @return the store.
 * @since 1.0.0
 */
public fun fileCheckpoints(fileSystem: FileSystem, directory: Path): CheckpointStore =
    FileCheckpoints(fileSystem, directory)

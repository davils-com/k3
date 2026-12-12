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
import java.util.concurrent.ConcurrentHashMap

internal class MemoryCheckpoints : CheckpointStore {
    private val checkpoints = ConcurrentHashMap<Pair<BucketName, ObjectKey>, Checkpoint>()

    override suspend fun load(bucket: BucketName, key: ObjectKey): Checkpoint? = checkpoints[bucket to key]

    override suspend fun save(checkpoint: Checkpoint): Boolean {
        checkpoints[checkpoint.bucket to checkpoint.key] = checkpoint
        return true
    }

    override suspend fun remove(bucket: BucketName, key: ObjectKey): Boolean {
        checkpoints.remove(bucket to key)
        return true
    }

    override fun toString(): String = "CheckpointStore(memory, size=${checkpoints.size})"
}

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

import com.davils.k3.core.model.BucketName
import com.davils.k3.core.model.ObjectKey

/**
 * Keeps the checkpoints of multipart uploads, one per bucket and key.
 *
 * A store is called from the coroutines of a transfer and must be safe to call concurrently.
 *
 * @since 1.0.0
 */
public interface CheckpointStore {
    /**
     * Loads the checkpoint of [bucket] and [key].
     *
     * @param bucket the bucket.
     * @param key the key.
     * @return the checkpoint, or `null` if there is none or it cannot be read.
     * @since 1.0.0
     */
    public suspend fun load(bucket: BucketName, key: ObjectKey): Checkpoint?

    /**
     * Saves [checkpoint], replacing the one of its bucket and key.
     *
     * @param checkpoint the checkpoint.
     * @return whether it was saved; an upload without a saved checkpoint is aborted when it fails.
     * @since 1.0.0
     */
    public suspend fun save(checkpoint: Checkpoint): Boolean

    /**
     * Removes the checkpoint of [bucket] and [key].
     *
     * @param bucket the bucket.
     * @param key the key.
     * @return whether no checkpoint is left.
     * @since 1.0.0
     */
    public suspend fun remove(bucket: BucketName, key: ObjectKey): Boolean
}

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
import com.davils.k3.core.model.UploadId

/**
 * The state of a multipart upload that lets an interrupted upload of the same content resume.
 *
 * @property bucket the bucket.
 * @property key the key.
 * @property uploadId the upload.
 * @property size the size of the content.
 * @property partSize the size of a part.
 * @since 1.0.0
 */
public class Checkpoint(
    public val bucket: BucketName,
    public val key: ObjectKey,
    public val uploadId: UploadId,
    public val size: Long,
    public val partSize: Long,
) {
    private val identity: List<Any> get() = listOf(bucket, key, uploadId, size, partSize)

    init {
        require(size >= 0) { "A checkpoint names a size of zero or more bytes" }
        require(partSize > 0) { "A checkpoint names a positive part size" }
    }

    override fun equals(other: Any?): Boolean = other is Checkpoint && other.identity == identity

    override fun hashCode(): Int = identity.hashCode()

    override fun toString(): String = "Checkpoint(bucket=${bucket.value}, size=$size, partSize=$partSize)"
}

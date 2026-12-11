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

package com.davils.k3.core.contract.multipart

import com.davils.k3.core.contract.internal.Descriptions
import com.davils.k3.core.model.BucketName
import com.davils.k3.core.model.ObjectKey
import com.davils.k3.core.model.UploadId
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * The `InitiateMultipartUploadResult` element of S3 for multipart uploads and copies.
 *
 * @property bucket the `Bucket` element.
 * @property key the `Key` element.
 * @property uploadId the `UploadId` element.
 * @since 1.0.0
 */
@Serializable
@SerialName("InitiateMultipartUploadResult")
public class InitiatedUpload(
    public val bucket: BucketName,
    public val key: ObjectKey,
    public val uploadId: UploadId,
) {
    private val identity: List<Any?> get() = listOf(bucket, key, uploadId)

    override fun equals(other: Any?): Boolean = other is InitiatedUpload && other.identity == identity

    override fun hashCode(): Int = identity.hashCode()

    override fun toString(): String = Descriptions.describe(
        name = "InitiatedUpload",
        parts = listOf(
            "bucket" to bucket,
            "key" to key,
            "uploadId" to uploadId,
        ),
    )
}

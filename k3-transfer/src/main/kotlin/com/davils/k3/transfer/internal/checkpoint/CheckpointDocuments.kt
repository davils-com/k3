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
import com.davils.k3.core.model.UploadId
import com.davils.k3.transfer.checkpoint.Checkpoint
import com.davils.kore.core.failure.isolated
import kotlinx.io.bytestring.ByteString
import kotlinx.io.bytestring.decodeToString
import kotlinx.io.bytestring.encodeToByteString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.longOrNull
import kotlinx.serialization.json.put

private const val BUCKET: String = "bucket"
private const val KEY: String = "key"
private const val UPLOAD_ID: String = "uploadId"
private const val SIZE: String = "size"
private const val PART_SIZE: String = "partSize"

internal object CheckpointDocuments {
    fun encode(checkpoint: Checkpoint): ByteString {
        val document = buildJsonObject {
            put(key = BUCKET, value = checkpoint.bucket.value)
            put(key = KEY, value = checkpoint.key.value)
            put(key = UPLOAD_ID, value = checkpoint.uploadId.value)
            put(key = SIZE, value = checkpoint.size)
            put(key = PART_SIZE, value = checkpoint.partSize)
        }
        return document.toString().encodeToByteString()
    }

    fun decodeOrNull(bytes: ByteString): Checkpoint? {
        val parsed = isolated { Json.parseToJsonElement(bytes.decodeToString()) }
        val root = parsed.getOrNull() as? JsonObject
        return root?.let(::checkpointOf)
    }

    private fun checkpointOf(root: JsonObject): Checkpoint? {
        val bucket = textOf(root, BUCKET)?.let(BucketName::parseOrNull)
        val key = textOf(root, KEY)?.let(ObjectKey::parseOrNull)
        val uploadId = textOf(root, UPLOAD_ID)?.let(UploadId::parseOrNull)
        val size = numberOf(root, SIZE)?.takeIf { found -> found >= 0 }
        val partSize = numberOf(root, PART_SIZE)?.takeIf { found -> found > 0 }
        val isComplete = bucket != null && key != null && uploadId != null && size != null && partSize != null
        if (!isComplete) return null
        return Checkpoint(bucket = bucket, key = key, uploadId = uploadId, size = size, partSize = partSize)
    }

    private fun textOf(root: JsonObject, name: String): String? =
        (root[name] as? JsonPrimitive)?.takeIf { primitive -> primitive.isString }?.content

    private fun numberOf(root: JsonObject, name: String): Long? =
        (root[name] as? JsonPrimitive)?.takeUnless { primitive -> primitive.isString }?.longOrNull
}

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

@file:OptIn(DavilsInternal::class)

package com.davils.k3.client.internal.engine

import com.davils.k3.client.objects.Conditions
import com.davils.k3.client.objects.ObjectLock
import com.davils.k3.core.contract.common.Tag
import com.davils.k3.core.encoding.UriEncoding
import com.davils.k3.core.encryption.Encryption
import com.davils.k3.core.model.BucketName
import com.davils.k3.core.model.Metadata
import com.davils.k3.core.model.ObjectKey
import com.davils.k3.core.model.StorageClass
import com.davils.k3.core.model.VersionId
import com.davils.kapi.runtime.core.conditional.HttpDate
import com.davils.kore.core.annotation.DavilsInternal
import com.davils.krypt.core.encoding.Base64
import kotlinx.serialization.builtins.MapSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.Json
import kotlin.time.Instant

private const val SSE: String = "x-amz-server-side-encryption"
private const val AES: String = "AES256"
private const val CUSTOMER: String = "server-side-encryption-customer-"
private const val COPY_PREFIX: String = "x-amz-copy-source-"
private const val OWN_PREFIX: String = "x-amz-"
private const val SLASH: String = "/"

private const val TAG_SEPARATOR: String = "&"

internal object Headers {
    const val METADATA: String = "x-amz-meta-"
    const val VERSION_ID: String = "versionId"

    private val context = MapSerializer(String.serializer(), String.serializer())

    fun encryption(encryption: Encryption?): Map<String, String> = when (encryption) {
        null -> emptyMap()

        Encryption.S3Managed -> mapOf(SSE to AES)

        is Encryption.Kms -> managed(
            algorithm = "aws:kms",
            keyId = encryption.keyId,
            values = encryption.context,
        ) +
            bucketKeyOf(encryption)

        is Encryption.DualLayerKms -> managed(
            algorithm = "aws:kms:dsse",
            keyId = encryption.keyId,
            values = encryption.context,
        )

        is Encryption.CustomerKey -> customer(encryption, isCopySource = false)
    }

    fun customer(key: Encryption.CustomerKey?, isCopySource: Boolean): Map<String, String> {
        val present = key ?: return emptyMap()
        val prefix = (COPY_PREFIX.takeIf { isCopySource } ?: OWN_PREFIX) + CUSTOMER
        return mapOf(
            prefix + "algorithm" to AES,
            prefix + "key" to present.key.reveal { bytes -> Base64.encode(bytes) },
            prefix + "key-md5" to present.keyMd5,
        )
    }

    fun metadata(metadata: Metadata): Map<String, String> = metadata.entries.mapKeys { (name, _) -> METADATA + name }

    fun tagging(tags: List<Tag>): Map<String, String> {
        if (tags.isEmpty()) return emptyMap()
        val text = tags.joinToString(TAG_SEPARATOR) { tag ->
            UriEncoding.component(tag.key) + "=" + UriEncoding.component(tag.value)
        }
        return mapOf("x-amz-tagging" to text)
    }

    fun lock(lock: ObjectLock?): Map<String, String> = optional(
        "x-amz-object-lock-mode" to lock?.mode?.value,
        "x-amz-object-lock-retain-until-date" to lock?.retainUntil?.toString(),
        "x-amz-object-lock-legal-hold" to lock?.legalHold?.value,
    )

    fun conditions(conditions: Conditions, isCopySource: Boolean = false): Map<String, String> {
        val prefix = COPY_PREFIX.takeIf { isCopySource }.orEmpty()
        return optional(
            prefix + "if-match" to conditions.ifMatch?.quoted,
            prefix + "if-none-match" to conditions.ifNoneMatch?.quoted,
            prefix + "if-modified-since" to conditions.ifModifiedSince?.let(::dateOf),
            prefix + "if-unmodified-since" to conditions.ifUnmodifiedSince?.let(::dateOf),
        )
    }

    fun copySource(bucket: BucketName, key: ObjectKey, versionId: VersionId?): String {
        val version = versionId?.let { found -> "?$VERSION_ID=" + UriEncoding.component(found.value) }.orEmpty()
        return SLASH + UriEncoding.component(bucket.value) + SLASH + UriEncoding.path(key.value) + version
    }

    fun stored(stored: Stored): Map<String, String> = metadata(stored.metadata) +
        tagging(stored.tags) +
        lock(stored.lock) +
        encryption(stored.encryption) +
        optional(
            "x-amz-storage-class" to stored.storageClass?.value,
            "cache-control" to stored.cacheControl,
            "content-disposition" to stored.contentDisposition,
            "content-encoding" to stored.contentEncoding,
            "content-language" to stored.contentLanguage,
        )

    fun optional(vararg entries: Pair<String, String?>): Map<String, String> =
        entries.mapNotNull { (name, value) -> value?.let { present -> name to present } }.toMap()

    private fun dateOf(instant: Instant): String = HttpDate(instant.epochSeconds).toString()

    private fun managed(algorithm: String, keyId: String?, values: Map<String, String>): Map<String, String> {
        val encodedContext = values.takeIf(Map<String, String>::isNotEmpty)?.let { entries ->
            Base64.encode(Json.encodeToString(context, entries).encodeToByteArray())
        }
        return mapOf(SSE to algorithm) + optional("$SSE-aws-kms-key-id" to keyId, "$SSE-context" to encodedContext)
    }

    data class Stored(
        val metadata: Metadata,
        val tags: List<Tag>,
        val lock: ObjectLock?,
        val encryption: Encryption?,
        val storageClass: StorageClass?,
        val cacheControl: String?,
        val contentDisposition: String?,
        val contentEncoding: String?,
        val contentLanguage: String?,
    )

    private fun bucketKeyOf(kms: Encryption.Kms): Map<String, String> =
        optional("$SSE-bucket-key-enabled" to kms.isBucketKeyEnabled?.toString())
}

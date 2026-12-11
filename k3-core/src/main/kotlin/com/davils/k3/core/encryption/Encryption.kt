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

@file:OptIn(DavilsInternal::class, LegacyCryptography::class)

package com.davils.k3.core.encryption

import com.davils.k3.core.checksum.internal.Digesting
import com.davils.kore.core.annotation.DavilsInternal
import com.davils.kore.core.collection.immutableMap
import com.davils.kore.core.text.SafeText
import com.davils.krypt.core.LegacyCryptography
import com.davils.krypt.core.SecretBytes
import com.davils.krypt.core.algorithm.DigestAlgorithm
import com.davils.krypt.core.encoding.Base64

private const val CUSTOMER_KEY_BYTES: Int = 32
private const val MAX_KEY_ID_LENGTH: Int = 2_048

/**
 * How S3 encrypts an object at rest.
 *
 * @since 1.0.0
 */
public sealed interface Encryption {
    /**
     * Keys S3 manages itself, `AES256`.
     *
     * @since 1.0.0
     */
    public data object S3Managed : Encryption

    /**
     * A key of AWS KMS, `aws:kms`.
     *
     * @property keyId the id or ARN of the key, or `null` for the key AWS manages for S3.
     * @property context the encryption context, which S3 binds to the object.
     * @property isBucketKeyEnabled whether S3 uses a bucket key, or `null` for the setting of the bucket.
     * @since 1.0.0
     */
    public class Kms private constructor(
        public val keyId: String?,
        public val context: Map<String, String>,
        public val isBucketKeyEnabled: Boolean?,
    ) : Encryption {
        override fun equals(other: Any?): Boolean = other is Kms &&
            other.keyId == keyId &&
            other.context == context &&
            other.isBucketKeyEnabled == isBucketKeyEnabled

        override fun hashCode(): Int = listOf(keyId, context, isBucketKeyEnabled).hashCode()

        override fun toString(): String = "Kms(${keyId?.let(SafeText::text) ?: DEFAULT_KEY}, ${context.keys})"

        /**
         * Making of KMS encryption.
         *
         * @since 1.0.0
         */
        public companion object {
            /**
             * Encryption with a KMS key.
             *
             * @param keyId the id or ARN of the key, or `null` for the key AWS manages for S3.
             * @param context the encryption context.
             * @param isBucketKeyEnabled whether S3 uses a bucket key, or `null` for the setting of the bucket.
             * @return the encryption, or `null` if [keyId] is blank, longer than 2048 characters or holds a control
             *   character, or a key or value of [context] holds a control character.
             * @since 1.0.0
             */
            public fun ofOrNull(
                keyId: String? = null,
                context: Map<String, String> = emptyMap(),
                isBucketKeyEnabled: Boolean? = null,
            ): Kms? {
                val isValid = isKeyId(keyId) && isContext(context)
                return Kms(keyId, context.immutableMap(), isBucketKeyEnabled).takeIf { isValid }
            }
        }
    }

    /**
     * Dual-layer encryption with a key of AWS KMS, `aws:kms:dsse`.
     *
     * @property keyId the id or ARN of the key, or `null` for the key AWS manages for S3.
     * @property context the encryption context, which S3 binds to the object.
     * @since 1.0.0
     */
    public class DualLayerKms private constructor(
        public val keyId: String?,
        public val context: Map<String, String>,
    ) : Encryption {
        override fun equals(other: Any?): Boolean =
            other is DualLayerKms && other.keyId == keyId && other.context == context

        override fun hashCode(): Int = listOf(keyId, context).hashCode()

        override fun toString(): String = "DualLayerKms(${keyId?.let(SafeText::text) ?: DEFAULT_KEY}, ${context.keys})"

        /**
         * Making of dual-layer KMS encryption.
         *
         * @since 1.0.0
         */
        public companion object {
            /**
             * Dual-layer encryption with a KMS key.
             *
             * @param keyId the id or ARN of the key, or `null` for the key AWS manages for S3.
             * @param context the encryption context.
             * @return the encryption, or `null` under the same rules as [Kms.ofOrNull].
             * @since 1.0.0
             */
            public fun ofOrNull(keyId: String? = null, context: Map<String, String> = emptyMap()): DualLayerKms? {
                val isValid = isKeyId(keyId) && isContext(context)
                return DualLayerKms(keyId, context.immutableMap()).takeIf { isValid }
            }
        }
    }

    /**
     * A 256-bit AES key the caller provides with every request, SSE-C. S3 keeps only a salted hash of it; losing the
     * key loses the object. The key stays a secret of krypt and is revealed only to build the headers of a request.
     *
     * @property key the key.
     * @property keyMd5 the Base64 of the MD5 of the key, which S3 uses to check that the key arrived intact.
     * @since 1.0.0
     */
    public class CustomerKey private constructor(public val key: SecretBytes, public val keyMd5: String) : Encryption {
        override fun equals(other: Any?): Boolean = other is CustomerKey && other.keyMd5 == keyMd5

        override fun hashCode(): Int = keyMd5.hashCode()

        override fun toString(): String = "CustomerKey(${SafeText.REDACTED})"

        /**
         * Making of customer keys.
         *
         * @since 1.0.0
         */
        public companion object {
            /**
             * The customer key [key]; it is copied, so the caller may destroy its own copy.
             *
             * @param key the key.
             * @return the customer key, or `null` if [key] is not 32 bytes long or was destroyed.
             * @since 1.0.0
             */
            public fun ofOrNull(key: SecretBytes): CustomerKey? {
                if (key.isDestroyed || key.size != CUSTOMER_KEY_BYTES) return null
                val copy = key.copy()
                val digester = Digesting.digester(DigestAlgorithm.Md5)
                copy.reveal { bytes -> digester.update(bytes) }
                return CustomerKey(copy, Base64.encode(digester.finish()))
            }
        }
    }

    private companion object {
        private const val DEFAULT_KEY: String = "aws/s3"

        private fun isKeyId(keyId: String?): Boolean {
            val present = keyId ?: return true
            val isSized = present.length in 1..MAX_KEY_ID_LENGTH
            return isSized && present.isNotBlank() && present.none(Char::isISOControl)
        }

        private fun isContext(context: Map<String, String>): Boolean =
            context.all { (key, value) -> key.none(Char::isISOControl) && value.none(Char::isISOControl) }
    }
}

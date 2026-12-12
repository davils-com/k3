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

package com.davils.k3.client.uploads

import com.davils.k3.client.internal.Descriptions
import com.davils.k3.core.checksum.Checksum
import com.davils.k3.core.model.ETag
import com.davils.k3.core.model.PartNumber

/**
 * A part S3 received, as the completion of an upload names it.
 *
 * @property number the number of the part.
 * @property eTag the entity tag S3 gave it.
 * @property checksum the checksum of the part, or `null` if S3 sent none.
 * @since 1.0.0
 */
public class UploadedPart(public val number: PartNumber, public val eTag: ETag, public val checksum: Checksum? = null) {
    private val identity: List<Any?> get() = listOf(number, eTag, checksum)

    override fun equals(other: Any?): Boolean = other is UploadedPart && other.identity == identity

    override fun hashCode(): Int = identity.hashCode()

    override fun toString(): String = Descriptions.describe(
        "UploadedPart",
        "number" to number.value,
        "eTag" to eTag.value,
        "checksum" to checksum,
    )
}

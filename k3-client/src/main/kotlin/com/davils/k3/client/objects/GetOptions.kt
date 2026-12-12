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

package com.davils.k3.client.objects

import com.davils.k3.client.internal.Descriptions
import com.davils.k3.core.encryption.Encryption
import com.davils.k3.core.model.PartNumber
import com.davils.k3.core.model.VersionId

/**
 * How an object is read.
 *
 * @property versionId the version, or `null` for the current one.
 * @property range the bytes to read, from the first to the last included, or `null` for all.
 * @property partNumber the part of a multipart object to read, or `null`.
 * @property conditions the preconditions.
 * @property customerKey the key the object was encrypted with by the customer, or `null`.
 * @property isChecksumVerified whether a full-object checksum S3 sends is verified before the last byte reaches the
 *   caller; a mismatch fails the read with `Failure.ChecksumMismatch`.
 * @throws IllegalArgumentException if [range] starts before zero or is empty, or both [range] and [partNumber] are
 *   set.
 * @since 1.0.0
 */
public class GetOptions(
    public val versionId: VersionId? = null,
    public val range: LongRange? = null,
    public val partNumber: PartNumber? = null,
    public val conditions: Conditions = Conditions.None,
    public val customerKey: Encryption.CustomerKey? = null,
    public val isChecksumVerified: Boolean = true,
) {
    private val identity: List<Any?>
        get() = listOf(versionId, range, partNumber, conditions, customerKey, isChecksumVerified)

    init {
        require(isReadable(range)) { "A range starts at zero or later and is not empty" }
        require(range == null || partNumber == null) { "A read asks for a range or a part, not both" }
    }

    private fun isReadable(range: LongRange?): Boolean {
        if (range == null) return true
        return range.first >= 0 && !range.isEmpty()
    }

    override fun equals(other: Any?): Boolean = other is GetOptions && other.identity == identity

    override fun hashCode(): Int = identity.hashCode()

    override fun toString(): String = Descriptions.describe(
        "GetOptions",
        "versionId" to versionId?.value,
        "range" to range,
        "partNumber" to partNumber?.value,
        "conditions" to conditions,
        "isChecksumVerified" to isChecksumVerified,
    )
}

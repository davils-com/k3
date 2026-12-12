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
import com.davils.k3.core.contract.listing.DeleteMarkerEntry
import com.davils.k3.core.contract.listing.ObjectVersion

/**
 * An entry of a listing of versions.
 *
 * @since 1.0.0
 */
public sealed interface VersionEntry {
    /**
     * A version of an object.
     *
     * @property version what S3 tells about it.
     * @since 1.0.0
     */
    public class Version(public val version: ObjectVersion) : VersionEntry {
        override fun equals(other: Any?): Boolean = other is Version && other.version == version

        override fun hashCode(): Int = version.hashCode()

        override fun toString(): String = Descriptions.describe(
            "VersionEntry.Version",
            "versionId" to version.versionId.value,
        )
    }

    /**
     * A delete marker.
     *
     * @property marker what S3 tells about it.
     * @since 1.0.0
     */
    public class DeleteMarker(public val marker: DeleteMarkerEntry) : VersionEntry {
        override fun equals(other: Any?): Boolean = other is DeleteMarker && other.marker == marker

        override fun hashCode(): Int = marker.hashCode()

        override fun toString(): String = Descriptions.describe(
            "VersionEntry.DeleteMarker",
            "versionId" to marker.versionId.value,
        )
    }

    /**
     * A common prefix that groups the keys up to the delimiter.
     *
     * @property prefix the prefix.
     * @since 1.0.0
     */
    public class Prefix(public val prefix: String) : VersionEntry {
        override fun equals(other: Any?): Boolean = other is Prefix && other.prefix == prefix

        override fun hashCode(): Int = prefix.hashCode()

        override fun toString(): String = "VersionEntry.Prefix"
    }
}

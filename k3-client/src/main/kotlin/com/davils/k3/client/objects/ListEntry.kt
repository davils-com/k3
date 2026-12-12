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
import com.davils.k3.core.contract.listing.ObjectSummary

/**
 * An entry of a listing of objects.
 *
 * @since 1.0.0
 */
public sealed interface ListEntry {
    /**
     * An object.
     *
     * @property summary what S3 tells about it.
     * @since 1.0.0
     */
    public class Object(public val summary: ObjectSummary) : ListEntry {
        override fun equals(other: Any?): Boolean = other is Object && other.summary == summary

        override fun hashCode(): Int = summary.hashCode()

        override fun toString(): String = Descriptions.describe("ListEntry.Object", "size" to summary.size)
    }

    /**
     * A common prefix that groups the keys up to the delimiter.
     *
     * @property prefix the prefix.
     * @since 1.0.0
     */
    public class Prefix(public val prefix: String) : ListEntry {
        override fun equals(other: Any?): Boolean = other is Prefix && other.prefix == prefix

        override fun hashCode(): Int = prefix.hashCode()

        override fun toString(): String = "ListEntry.Prefix"
    }
}

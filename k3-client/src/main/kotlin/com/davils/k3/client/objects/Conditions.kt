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
import com.davils.k3.core.model.ETag
import kotlin.time.Instant

/**
 * The preconditions of a request on an object. A request whose precondition does not hold fails with
 * `PreconditionFailed` or, for [ifNoneMatch] and [ifModifiedSince] on a read, with `NotModified`.
 *
 * @property ifMatch the entity tag the object must have, or `null`.
 * @property ifNoneMatch the entity tag the object must not have, or `null`.
 * @property ifModifiedSince the object must have changed after it, or `null`.
 * @property ifUnmodifiedSince the object must not have changed after it, or `null`.
 * @since 1.0.0
 */
public class Conditions(
    public val ifMatch: ETag? = null,
    public val ifNoneMatch: ETag? = null,
    public val ifModifiedSince: Instant? = null,
    public val ifUnmodifiedSince: Instant? = null,
) {
    private val identity: List<Any?> get() = listOf(ifMatch, ifNoneMatch, ifModifiedSince, ifUnmodifiedSince)

    override fun equals(other: Any?): Boolean = other is Conditions && other.identity == identity

    override fun hashCode(): Int = identity.hashCode()

    override fun toString(): String = Descriptions.describe(
        "Conditions",
        "ifMatch" to ifMatch?.value,
        "ifNoneMatch" to ifNoneMatch?.value,
        "ifModifiedSince" to ifModifiedSince,
        "ifUnmodifiedSince" to ifUnmodifiedSince,
    )

    /**
     * The conditions that always hold.
     *
     * @since 1.0.0
     */
    public companion object {
        /**
         * No preconditions.
         *
         * @since 1.0.0
         */
        public val None: Conditions = Conditions()
    }
}

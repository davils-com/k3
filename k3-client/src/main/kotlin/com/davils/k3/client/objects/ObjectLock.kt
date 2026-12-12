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
import com.davils.k3.core.model.LegalHoldStatus
import com.davils.k3.core.model.RetentionMode
import kotlin.time.Instant

/**
 * The object lock of an object: a retention until a time, a legal hold, or both.
 *
 * @property mode the mode of the retention, or `null` for none.
 * @property retainUntil when the retention ends, or `null` for none.
 * @property legalHold the legal hold, or `null` for none.
 * @since 1.0.0
 */
public class ObjectLock(
    public val mode: RetentionMode? = null,
    public val retainUntil: Instant? = null,
    public val legalHold: LegalHoldStatus? = null,
) {
    private val identity: List<Any?> get() = listOf(mode, retainUntil, legalHold)

    override fun equals(other: Any?): Boolean = other is ObjectLock && other.identity == identity

    override fun hashCode(): Int = identity.hashCode()

    override fun toString(): String = Descriptions.describe(
        "ObjectLock",
        "mode" to mode?.value,
        "retainUntil" to retainUntil,
        "legalHold" to legalHold?.value,
    )
}

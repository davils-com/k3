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

package com.davils.k3.client.internal.validation

import com.davils.k3.client.ViolationCodes
import com.davils.kontinuity.core.InstanceName
import com.davils.kore.core.validation.ValidationScope
import kotlin.reflect.KProperty
import kotlin.time.Duration

private const val MAX_NAME_LENGTH: Int = 64

internal fun ValidationScope.positive(property: KProperty<*>, duration: Duration) {
    if (duration.isPositive() && duration.isFinite()) return
    fail(property, "must be positive and finite", ViolationCodes.INVALID_DURATION)
}

internal fun ValidationScope.within(property: KProperty<*>, value: Long, range: LongRange) {
    if (value in range) return
    fail(property, "must be between ${range.first} and ${range.last}", ViolationCodes.INVALID_SIZE)
}

internal fun ValidationScope.identifier(property: KProperty<*>, name: String) {
    if (name.length <= MAX_NAME_LENGTH && InstanceName.ofOrNull(name) != null) return
    fail(
        property,
        "must be 1 to $MAX_NAME_LENGTH lower case letters, digits, hyphens and underscores in parts joined by dots, " +
            "each part starting with a letter",
        ViolationCodes.INVALID_NAME,
    )
}

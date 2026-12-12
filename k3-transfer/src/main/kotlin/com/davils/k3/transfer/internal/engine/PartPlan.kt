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

package com.davils.k3.transfer.internal.engine

import com.davils.k3.core.Limits

internal class PartPlan(val size: Long, val partSize: Long) {
    val count: Int = ((size + partSize - 1) / partSize).toInt()

    fun rangeOf(index: Int): LongRange {
        val start = index * partSize
        return start until minOf(a = size, b = start + partSize)
    }

    companion object {
        fun of(size: Long, preferred: Long): PartPlan {
            val parts = Limits.LAST_PART_NUMBER.toLong()
            val smallest = (size + parts - 1) / parts
            return PartPlan(size, maxOf(a = preferred, b = smallest))
        }
    }
}

internal val LongRange.length: Long get() = last - first + 1

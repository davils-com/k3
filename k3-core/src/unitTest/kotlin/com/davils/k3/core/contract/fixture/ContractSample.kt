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

package com.davils.k3.core.contract.fixture

import com.davils.kxml.serialization.XmlDecoding
import com.davils.kxml.serialization.XmlFormat
import kotlinx.serialization.KSerializer

internal class ContractSample<T : Any>(
    val serializer: KSerializer<T>,
    val full: T,
    val minimal: T,
    val hasRequired: Boolean,
) {
    val root: String get() = serializer.descriptor.serialName

    fun fullAfter(format: XmlFormat): T = roundTrip(format, full)

    fun minimalAfter(format: XmlFormat): T = roundTrip(format, minimal)

    fun isEmptyAccepted(format: XmlFormat): Boolean =
        format.decodeOrFailure(serializer, "<$root/>") is XmlDecoding.Decoded

    private fun roundTrip(format: XmlFormat, value: T): T {
        val text = format.encodeToString(serializer, value)
        return format.decodeFromString(serializer, text)
    }
}

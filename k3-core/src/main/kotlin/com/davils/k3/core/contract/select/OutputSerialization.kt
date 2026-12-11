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

package com.davils.k3.core.contract.select

import com.davils.k3.core.contract.internal.Descriptions
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * The `OutputSerialization` element of S3 for S3 Select.
 *
 * @property csv the `CSV` element, or `null` if absent.
 * @property json the `JSON` element, or `null` if absent.
 * @since 1.0.0
 */
@Serializable
@SerialName("OutputSerialization")
public class OutputSerialization(
    @SerialName("CSV")
    public val csv: CsvOutput? = null,
    @SerialName("JSON")
    public val json: JsonOutput? = null,
) {
    private val identity: List<Any?> get() = listOf(csv, json)

    override fun equals(other: Any?): Boolean = other is OutputSerialization && other.identity == identity

    override fun hashCode(): Int = identity.hashCode()

    override fun toString(): String = Descriptions.describe(
        name = "OutputSerialization",
        parts = listOf(
            "csv" to csv,
            "json" to json,
        ),
    )
}

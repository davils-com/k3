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
 * The `SelectObjectContentRequest` element of S3 for S3 Select.
 *
 * @property expression the `Expression` element.
 * @property expressionType the `ExpressionType` element.
 * @property requestProgress the `RequestProgress` element, or `null` if absent.
 * @property inputSerialization the `InputSerialization` element.
 * @property outputSerialization the `OutputSerialization` element.
 * @property scanRange the `ScanRange` element, or `null` if absent.
 * @since 1.0.0
 */
@Serializable
@SerialName("SelectObjectContentRequest")
public class SelectRequest(
    public val expression: String,
    public val expressionType: String,
    public val requestProgress: RequestProgress? = null,
    public val inputSerialization: InputSerialization,
    public val outputSerialization: OutputSerialization,
    public val scanRange: ScanRange? = null,
) {
    private val identity: List<Any?>
        get() = listOf(
            expression,
            expressionType,
            requestProgress,
            inputSerialization,
            outputSerialization,
            scanRange,
        )

    override fun equals(other: Any?): Boolean = other is SelectRequest && other.identity == identity

    override fun hashCode(): Int = identity.hashCode()

    override fun toString(): String = Descriptions.describe(
        name = "SelectRequest",
        parts = listOf(
            "expression" to expression,
            "expressionType" to expressionType,
            "requestProgress" to requestProgress,
            "inputSerialization" to inputSerialization,
            "outputSerialization" to outputSerialization,
            "scanRange" to scanRange,
        ),
    )
}

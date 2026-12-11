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

package com.davils.k3.core.contract.notification

import com.davils.k3.core.contract.internal.Descriptions
import com.davils.k3.core.model.NotificationEvent
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * The `CloudFunctionConfiguration` element of S3 for the event notifications of a bucket.
 *
 * @property id the `Id` element, or `null` if absent.
 * @property cloudFunction the `CloudFunction` element.
 * @property events the `Event` elements.
 * @property filter the `Filter` element, or `null` if absent.
 * @since 1.0.0
 */
@Serializable
@SerialName("CloudFunctionConfiguration")
public class LambdaConfiguration(
    @SerialName("Id")
    public val id: String? = null,
    public val cloudFunction: String,
    @SerialName("Event")
    public val events: List<NotificationEvent> = emptyList(),
    public val filter: NotificationFilter? = null,
) {
    private val identity: List<Any?> get() = listOf(id, cloudFunction, events, filter)

    override fun equals(other: Any?): Boolean = other is LambdaConfiguration && other.identity == identity

    override fun hashCode(): Int = identity.hashCode()

    override fun toString(): String = Descriptions.describe(
        name = "LambdaConfiguration",
        parts = listOf(
            "id" to id,
            "cloudFunction" to cloudFunction,
            "events" to events,
            "filter" to filter,
        ),
    )
}

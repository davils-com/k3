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
 * The `QueueConfiguration` element of S3 for the event notifications of a bucket.
 *
 * @property id the `Id` element, or `null` if absent.
 * @property queue the `Queue` element.
 * @property events the `Event` elements.
 * @property filter the `Filter` element, or `null` if absent.
 * @since 1.0.0
 */
@Serializable
@SerialName("QueueConfiguration")
public class QueueConfiguration(
    @SerialName("Id")
    public val id: String? = null,
    public val queue: String,
    @SerialName("Event")
    public val events: List<NotificationEvent> = emptyList(),
    public val filter: NotificationFilter? = null,
) {
    private val identity: List<Any?> get() = listOf(id, queue, events, filter)

    override fun equals(other: Any?): Boolean = other is QueueConfiguration && other.identity == identity

    override fun hashCode(): Int = identity.hashCode()

    override fun toString(): String = Descriptions.describe(
        name = "QueueConfiguration",
        parts = listOf(
            "id" to id,
            "queue" to queue,
            "events" to events,
            "filter" to filter,
        ),
    )
}

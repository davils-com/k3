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
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * The `NotificationConfiguration` element of S3 for the event notifications of a bucket.
 *
 * @property topicConfigurations the `TopicConfiguration` elements.
 * @property queueConfigurations the `QueueConfiguration` elements.
 * @property lambdaConfigurations the `CloudFunctionConfiguration` elements.
 * @property eventBridgeConfiguration the `EventBridgeConfiguration` element, or `null` if absent.
 * @since 1.0.0
 */
@Serializable
@SerialName("NotificationConfiguration")
public class NotificationConfiguration(
    @SerialName("TopicConfiguration")
    public val topicConfigurations: List<TopicConfiguration> = emptyList(),
    @SerialName("QueueConfiguration")
    public val queueConfigurations: List<QueueConfiguration> = emptyList(),
    @SerialName("CloudFunctionConfiguration")
    public val lambdaConfigurations: List<LambdaConfiguration> = emptyList(),
    public val eventBridgeConfiguration: EventBridgeConfiguration? = null,
) {
    private val identity: List<Any?>
        get() = listOf(
            topicConfigurations,
            queueConfigurations,
            lambdaConfigurations,
            eventBridgeConfiguration,
        )

    override fun equals(other: Any?): Boolean = other is NotificationConfiguration && other.identity == identity

    override fun hashCode(): Int = identity.hashCode()

    override fun toString(): String = Descriptions.describe(
        name = "NotificationConfiguration",
        parts = listOf(
            "topicConfigurations" to topicConfigurations,
            "queueConfigurations" to queueConfigurations,
            "lambdaConfigurations" to lambdaConfigurations,
            "eventBridgeConfiguration" to eventBridgeConfiguration,
        ),
    )
}

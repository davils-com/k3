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

package com.davils.k3.core.contract.website

import com.davils.k3.core.contract.internal.Descriptions
import com.davils.kxml.serialization.annotation.XmlWrapped
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * The `WebsiteConfiguration` element of S3 for the website configuration of a bucket.
 *
 * @property errorDocument the `ErrorDocument` element, or `null` if absent.
 * @property indexDocument the `IndexDocument` element, or `null` if absent.
 * @property redirectAllRequestsTo the `RedirectAllRequestsTo` element, or `null` if absent.
 * @property routingRules the `RoutingRule` elements inside the `RoutingRules` element.
 * @since 1.0.0
 */
@Serializable
@SerialName("WebsiteConfiguration")
public class WebsiteConfiguration(
    public val errorDocument: WebsiteErrorDocument? = null,
    public val indexDocument: IndexDocument? = null,
    public val redirectAllRequestsTo: RedirectAllRequestsTo? = null,
    @XmlWrapped("RoutingRule")
    public val routingRules: List<RoutingRule> = emptyList(),
) {
    private val identity: List<Any?> get() = listOf(errorDocument, indexDocument, redirectAllRequestsTo, routingRules)

    override fun equals(other: Any?): Boolean = other is WebsiteConfiguration && other.identity == identity

    override fun hashCode(): Int = identity.hashCode()

    override fun toString(): String = Descriptions.describe(
        name = "WebsiteConfiguration",
        parts = listOf(
            "errorDocument" to errorDocument,
            "indexDocument" to indexDocument,
            "redirectAllRequestsTo" to redirectAllRequestsTo,
            "routingRules" to routingRules,
        ),
    )
}

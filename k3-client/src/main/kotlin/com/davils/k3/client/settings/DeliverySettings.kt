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

package com.davils.k3.client.settings

import com.davils.k3.client.internal.settings.SettingFactory
import com.davils.k3.core.contract.accelerate.AccelerateConfiguration
import com.davils.k3.core.contract.cors.CorsConfiguration
import com.davils.k3.core.contract.payment.RequestPaymentConfiguration
import com.davils.k3.core.contract.website.WebsiteConfiguration

/**
 * How a bucket serves its objects: cross-origin rules, static websites, Transfer Acceleration and who pays.
 *
 * @since 1.0.0
 */
public class DeliverySettings internal constructor(factory: SettingFactory) {
    /**
     * The rules of cross-origin resource sharing.
     *
     * @since 1.0.0
     */
    public val cors: RemovableSetting<CorsConfiguration> =
        factory.setting(resource = "cors", name = "Cors", serializer = CorsConfiguration.serializer())

    /**
     * The static website.
     *
     * @since 1.0.0
     */
    public val website: RemovableSetting<WebsiteConfiguration> =
        factory.setting(resource = "website", name = "Website", serializer = WebsiteConfiguration.serializer())

    /**
     * Transfer Acceleration.
     *
     * @since 1.0.0
     */
    public val accelerate: Setting<AccelerateConfiguration> =
        factory.setting(resource = "accelerate", name = "Accelerate", serializer = AccelerateConfiguration.serializer())

    /**
     * Who pays for requests and transfers.
     *
     * @since 1.0.0
     */
    public val requestPayment: Setting<RequestPaymentConfiguration> =
        factory.setting(
            resource = "requestPayment",
            name = "RequestPayment",
            serializer = RequestPaymentConfiguration.serializer(),
        )

    override fun toString(): String = "DeliverySettings"
}

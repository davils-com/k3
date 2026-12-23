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

package com.davils.k3.transfer

import com.davils.k3.client.Client
import com.davils.k3.client.ClientConfiguration
import com.davils.k3.transfer.internal.engine.PartGuard
import com.davils.k3.transfer.internal.store.ClientStore
import com.davils.kontinuity.core.Environment
import com.davils.kontinuity.core.environment
import kotlinx.coroutines.CoroutineScope

private const val SUFFIX: String = ".transfer"

/**
 * Creates a [Transfer] that moves objects through [client] and runs every transfer as a coroutine of [scope].
 *
 * An exception of the code a caller hands in fails its transfer like any exception of a coroutine, so [scope] should
 * carry a `SupervisorJob` when one failing transfer must not cancel the others. Such an exception is logged and goes to
 * [TransferBuilder.failures], so it is not lost when nobody awaits the job.
 *
 * The bulkhead and the retry of its parts are kontinuity instances named after the client, such as
 * `billing.transfer.parts`; they report to the meters, the tracer and the events of the client and log to the logger
 * of the transfer.
 *
 * @param client the client every request goes through, with its resilience, limits and credentials.
 * @param scope the scope of the transfers.
 * @param configure describes the transfer.
 * @return the transfer.
 * @throws com.davils.kore.core.validation.report.ValidationException if the description has errors; every error is
 *   reported at once.
 * @since 1.0.0
 */
public fun transfer(client: Client, scope: CoroutineScope, configure: TransferBuilder.() -> Unit = {}): Transfer {
    val builder = TransferBuilder()
    builder.configure()
    val configuration = builder.build()
    val name = client.configuration.name + SUFFIX
    val guard = PartGuard(
        name = name,
        configuration = configuration,
        environment = resilienceOf(client.configuration, configuration),
    )
    return Transfer(
        store = ClientStore(client),
        scope = scope,
        configuration = configuration,
        guard = guard,
        name = name,
    )
}

private fun resilienceOf(client: ClientConfiguration, transfer: TransferConfiguration): Environment = environment {
    tracer = client.tracer
    client.meters?.let { registry -> meters(registry) }
    client.events?.let { bus -> events(bus) }
    logging { logger = transfer.logger }
}

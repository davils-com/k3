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

import com.davils.k3.core.failure.Failure
import com.davils.kore.core.outcome.Outcome
import kotlinx.coroutines.flow.Flow

/**
 * Settings of a bucket kept by id, such as its analytics, inventory or metrics configurations. An id is refused
 * before anything is sent if it is blank or longer than 64 characters.
 *
 * Every function is safe to call from several coroutines at once.
 *
 * @param T the document of one configuration.
 * @since 1.0.0
 */
public interface SettingCatalog<T> {
    /**
     * Reads the configuration [id].
     *
     * @param id the id.
     * @return the configuration, or the failure.
     * @since 1.0.0
     */
    public suspend fun get(id: String): Outcome<T, Failure>

    /**
     * Makes or replaces the configuration [id].
     *
     * @param id the id.
     * @param value the configuration.
     * @return nothing, or the failure.
     * @since 1.0.0
     */
    public suspend fun put(id: String, value: T): Outcome<Unit, Failure>

    /**
     * Removes the configuration [id].
     *
     * @param id the id.
     * @return nothing, or the failure.
     * @since 1.0.0
     */
    public suspend fun delete(id: String): Outcome<Unit, Failure>

    /**
     * Lists the configurations, page by page as the flow is collected.
     *
     * @return the configurations; a failure ends the flow as its last element.
     * @since 1.0.0
     */
    public fun list(): Flow<Outcome<T, Failure>>
}

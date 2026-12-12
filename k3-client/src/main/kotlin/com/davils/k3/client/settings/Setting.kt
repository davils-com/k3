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

/**
 * A setting of a bucket that can be read and replaced. Every write carries the `Content-MD5` S3 requires and is
 * idempotent.
 *
 * @param T the document of the setting.
 * @since 1.0.0
 */
public interface Setting<T> : ReadableSetting<T> {
    /**
     * Replaces the setting with [value].
     *
     * @param value the new setting.
     * @return nothing, or the failure.
     * @since 1.0.0
     */
    public suspend fun put(value: T): Outcome<Unit, Failure>
}

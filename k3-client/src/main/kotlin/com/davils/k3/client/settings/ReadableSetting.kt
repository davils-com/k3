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
 * A setting of a bucket that can be read.
 *
 * Every function is safe to call from several coroutines at once.
 *
 * @param T the document of the setting.
 * @since 1.0.0
 */
public interface ReadableSetting<out T> {
    /**
     * Reads the setting.
     *
     * @return the setting, or the failure; a setting that was never made is a failure with the code S3 sends for it.
     * @since 1.0.0
     */
    public suspend fun get(): Outcome<T, Failure>
}

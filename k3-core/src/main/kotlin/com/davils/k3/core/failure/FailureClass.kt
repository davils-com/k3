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

package com.davils.k3.core.failure

/**
 * Whether a failed call may succeed when it is made again, which decides what K3 retries.
 *
 * @since 1.0.0
 */
public enum class FailureClass {
    /**
     * The call did not take effect and may succeed later, such as when S3 throttles or a connection could not be
     * opened.
     *
     * @since 1.0.0
     */
    Transient,

    /**
     * The call fails the same way when made again, such as when a key does not exist or access is denied.
     *
     * @since 1.0.0
     */
    Permanent,

    /**
     * Whether the call took effect is unknown, such as when a connection broke after the request was sent. Only a
     * read-only or idempotent call is retried after it.
     *
     * @since 1.0.0
     */
    Uncertain,
}

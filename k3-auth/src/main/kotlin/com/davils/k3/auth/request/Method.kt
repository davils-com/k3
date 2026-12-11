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

package com.davils.k3.auth.request

/**
 * The HTTP methods S3 uses.
 *
 * @property wireName the method as HTTP writes it.
 * @since 1.0.0
 */
public enum class Method(public val wireName: String) {
    /**
     * `GET`.
     *
     * @since 1.0.0
     */
    Get(wireName = "GET"),

    /**
     * `PUT`.
     *
     * @since 1.0.0
     */
    Put(wireName = "PUT"),

    /**
     * `POST`.
     *
     * @since 1.0.0
     */
    Post(wireName = "POST"),

    /**
     * `DELETE`.
     *
     * @since 1.0.0
     */
    Delete(wireName = "DELETE"),

    /**
     * `HEAD`.
     *
     * @since 1.0.0
     */
    Head(wireName = "HEAD"),
}

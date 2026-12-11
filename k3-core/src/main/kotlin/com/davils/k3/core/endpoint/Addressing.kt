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

package com.davils.k3.core.endpoint

/**
 * How a bucket is named in a request.
 *
 * @since 1.0.0
 */
public enum class Addressing {
    /**
     * Virtual-hosted on AWS whenever the bucket name allows it, path-style everywhere else.
     *
     * @since 1.0.0
     */
    Auto,

    /**
     * The bucket as the first label of the host, `bucket.host/key`, whenever the bucket name and the host allow it.
     *
     * @since 1.0.0
     */
    VirtualHosted,

    /**
     * The bucket as the first segment of the path, `host/bucket/key`, as most compatible services expect it.
     *
     * @since 1.0.0
     */
    PathStyle,
}

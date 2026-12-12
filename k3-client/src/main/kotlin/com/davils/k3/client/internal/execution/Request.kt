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

package com.davils.k3.client.internal.execution

import com.davils.k3.auth.request.Method
import com.davils.k3.auth.request.QueryParameter
import com.davils.k3.core.endpoint.Endpoint
import com.davils.k3.core.model.BucketName
import com.davils.k3.core.model.ObjectKey

internal data class Request(
    val operation: String,
    val method: Method,
    val safety: Safety,
    val bucket: BucketName? = null,
    val key: ObjectKey? = null,
    val query: List<QueryParameter> = emptyList(),
    val headers: Map<String, String> = emptyMap(),
    val content: Content = Content.Empty,
    val endpoint: Endpoint? = null,
    val service: String = SERVICE,
) {
    val isReplayable: Boolean get() = content !is Content.Stream

    companion object {
        const val SERVICE: String = "s3"
    }
}

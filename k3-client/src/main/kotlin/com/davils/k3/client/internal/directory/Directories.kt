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

package com.davils.k3.client.internal.directory

import com.davils.k3.client.ClientConfiguration
import com.davils.k3.client.internal.execution.Request
import com.davils.k3.client.internal.execution.Route
import com.davils.k3.core.endpoint.Addressing
import com.davils.k3.core.endpoint.Endpoint

private const val AWS: String = "amazonaws.com"

internal object Directories {
    const val SERVICE: String = "s3express"

    const val CREATE_SESSION: String = "CreateSession"

    const val LIST: String = "ListDirectoryBuckets"

    private val control: Set<String> = setOf(
        LIST,
        "CreateBucket",
        "DeleteBucket",
        "GetBucketPolicy",
        "PutBucketPolicy",
        "DeleteBucketPolicy",
        "GetBucketEncryption",
        "PutBucketEncryption",
        "DeleteBucketEncryption",
        "GetBucketLifecycle",
        "PutBucketLifecycle",
        "DeleteBucketLifecycle",
    )

    fun serviceOf(request: Request): String = SERVICE.takeIf { isDirectory(request) } ?: request.service

    fun isSessionSigned(request: Request): Boolean {
        val isDirectoryBucket = request.bucket?.isDirectory == true
        return isDirectoryBucket && request.operation != CREATE_SESSION && request.operation !in control
    }

    fun routeOf(request: Request, configuration: ClientConfiguration): Route? {
        val isRouted = configuration.endpoint.isAws && isDirectory(request)
        val region = configuration.region.takeIf { isRouted } ?: return null
        val isControl = request.operation in control
        val zonal = "https://s3express-${request.bucket?.zone.orEmpty()}.${region.value}.$AWS"
        val host = "https://s3express-control.${region.value}.$AWS".takeIf { isControl } ?: zonal
        val addressing = Addressing.PathStyle.takeIf { isControl } ?: Addressing.VirtualHosted
        return Endpoint.parseOrNull(host)?.let { endpoint ->
            Route(endpoint = endpoint, bucket = request.bucket, addressing = addressing, region = region)
        }
    }

    private fun isDirectory(request: Request): Boolean =
        request.bucket?.isDirectory == true || request.operation == LIST
}

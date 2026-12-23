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

import com.davils.k3.client.ClientConfiguration
import com.davils.k3.core.endpoint.Endpoint
import com.davils.k3.core.failure.ErrorCode
import com.davils.k3.core.failure.Failure
import com.davils.k3.core.model.BucketName
import com.davils.k3.core.model.Region
import com.davils.kore.core.failure.isolated
import com.davils.kore.kheck.Logger
import com.davils.kore.kheck.warn
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicLong
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Instant

private const val MAX_REGIONS: Int = 1_024
private const val DOT: String = "."

internal class Corrections(private val configuration: ClientConfiguration, private val logger: Logger) {
    private val offset = AtomicLong(0)

    private val regions = ConcurrentHashMap<BucketName, Region>()

    private val regionMark: String = DOT + configuration.region.value + DOT

    private val isRedirectable: Boolean = configuration.endpoint.isAws && regionMark in configuration.endpoint.host

    fun now(): Instant = configuration.clock.now() + offset.get().milliseconds

    fun regionOf(bucket: BucketName?): Region = bucket?.let(regions::get) ?: configuration.region

    fun endpointOf(region: Region): Endpoint {
        if (region == configuration.region || !isRedirectable) return configuration.endpoint
        val moved = configuration.endpoint.toString().replace(
            oldValue = regionMark,
            newValue = DOT + region.value + DOT,
        )
        return Endpoint.parseOrNull(moved) ?: configuration.endpoint
    }

    fun correct(request: Request, failure: Failure, serverTime: Instant?): Boolean {
        val service = failure as? Failure.Service ?: return false
        val isSkewed = service.code == ErrorCode.RequestTimeTooSkewed
        val isRedirected = !isSkewed && redirected(request.bucket, service)
        val isClockCorrected = isSkewed && skewed(serverTime)
        return isClockCorrected || isRedirected
    }

    private fun skewed(serverTime: Instant?): Boolean {
        val server = serverTime ?: return false
        val corrected = (server - configuration.clock.now()).inWholeMilliseconds
        val previous = offset.getAndSet(corrected)
        isolated {
            logger.warn {
                field(name = "client", value = configuration.name)
                field(name = "offsetMillis", value = corrected)
                "corrected the clock by the offset S3 reported"
            }
        }
        return previous != corrected
    }

    private fun redirected(bucket: BucketName?, service: Failure.Service): Boolean {
        val region = service.region?.takeIf { found -> bucket != null && isNew(bucket, service.code, found) }
        if (bucket == null || region == null) return false
        regions[bucket] = region
        isolated {
            logger.warn {
                field(name = "client", value = configuration.name)
                field(name = "region", value = region.value)
                "S3 answered that a bucket lives in another region"
            }
        }
        return true
    }

    private fun isNew(bucket: BucketName, code: ErrorCode, region: Region): Boolean {
        val isRoom = regions.size < MAX_REGIONS
        return code.isRedirect && isRedirectable && isRoom && regions[bucket] != region
    }
}

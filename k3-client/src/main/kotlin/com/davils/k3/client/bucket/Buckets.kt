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

package com.davils.k3.client.bucket

import com.davils.k3.auth.request.Method
import com.davils.k3.auth.request.QueryParameter
import com.davils.k3.client.ClientConfiguration
import com.davils.k3.client.internal.engine.Headers
import com.davils.k3.client.internal.engine.Pages
import com.davils.k3.client.internal.execution.Codec
import com.davils.k3.client.internal.execution.Content
import com.davils.k3.client.internal.execution.Executor
import com.davils.k3.client.internal.execution.Request
import com.davils.k3.client.internal.execution.Safety
import com.davils.k3.core.contract.bucket.BucketListing
import com.davils.k3.core.contract.bucket.BucketSummary
import com.davils.k3.core.contract.bucket.CreateBucketConfiguration
import com.davils.k3.core.contract.bucket.LocationConstraint
import com.davils.k3.core.failure.Failure
import com.davils.k3.core.model.BucketName
import com.davils.k3.core.model.Region
import com.davils.kore.core.outcome.Outcome
import com.davils.kore.core.outcome.map
import kotlinx.coroutines.flow.Flow

private const val PAGE: String = "1000"
private const val LEGACY_EUROPE: String = "EU"
private const val XML: String = "application/xml"

/**
 * The buckets of the account: create, delete, test and list them.
 *
 * Every function is safe to call from several coroutines at once. Every call returns its failure as a value and is
 * retried as [com.davils.k3.client.ResilienceConfiguration] describes.
 *
 * @since 1.0.0
 */
public class Buckets internal constructor(
    private val executor: Executor,
    private val configuration: ClientConfiguration,
) {
    /**
     * Creates the bucket [name].
     *
     * @param name the bucket.
     * @param creation how it is created.
     * @return nothing, or the failure; a bucket the account already owns fails with `BucketAlreadyOwnedByYou` outside
     *   `us-east-1`.
     * @since 1.0.0
     */
    public suspend fun create(name: BucketName, creation: BucketCreation = BucketCreation()): Outcome<Unit, Failure> {
        val region = creation.region ?: configuration.region
        val lock = Headers.optional(OBJECT_LOCK to "true".takeIf { creation.isObjectLockEnabled })
        val ownership = Headers.optional(OWNERSHIP to creation.ownership?.value)
        val document = region.takeUnless { found -> found == Region.UsEast1 }?.let { constrained ->
            Codec.encode(CreateBucketConfiguration.serializer(), CreateBucketConfiguration(constrained.value))
        }
        val request = Request(
            operation = "CreateBucket",
            method = Method.Put,
            safety = Safety.Idempotent,
            bucket = name,
            headers = lock + ownership,
            content = document?.let { bytes -> Content.Bytes(bytes, XML) } ?: Content.Empty,
        )
        return executor.execute(request).map { }
    }

    /**
     * Deletes the bucket [name], which must be empty.
     *
     * @param name the bucket.
     * @return nothing, or the failure.
     * @since 1.0.0
     */
    public suspend fun delete(name: BucketName): Outcome<Unit, Failure> {
        val request = Request(
            operation = "DeleteBucket",
            method = Method.Delete,
            safety = Safety.Idempotent,
            bucket = name,
        )
        return executor.execute(request).map { }
    }

    /**
     * Tests whether the bucket [name] exists and the account may use it.
     *
     * @param name the bucket.
     * @return `true`, `false` if S3 answered that it does not exist, or the failure, such as `AccessDenied` for a
     *   bucket of another account.
     * @since 1.0.0
     */
    public suspend fun exists(name: BucketName): Outcome<Boolean, Failure> {
        val request = Request(operation = "HeadBucket", method = Method.Head, safety = Safety.ReadOnly, bucket = name)
        val outcome = executor.execute(request).map { true }
        val failure = (outcome as? Outcome.Failure)?.failure as? Failure.Service
        if (failure?.isNotFound == true) return Outcome.Success(false)
        return outcome
    }

    /**
     * The region of the bucket [name].
     *
     * @param name the bucket.
     * @return the region, or the failure.
     * @since 1.0.0
     */
    public suspend fun region(name: BucketName): Outcome<Region, Failure> {
        val request = Request(
            operation = "GetBucketLocation",
            method = Method.Get,
            safety = Safety.ReadOnly,
            bucket = name,
            query = listOf(QueryParameter(LOCATION)),
        )
        return when (val constraint = executor.decoded(request, LocationConstraint.serializer())) {
            is Outcome.Failure -> constraint
            is Outcome.Success -> regionOf(constraint.value.value)
        }
    }

    /**
     * Lists the buckets of the account, page by page as the flow is collected.
     *
     * @param prefix only buckets whose name starts with it, or `null` for all.
     * @return the buckets; a failure ends the flow as its last element.
     * @since 1.0.0
     */
    public fun list(prefix: String? = null): Flow<Outcome<BucketSummary, Failure>> =
        Pages.of<BucketListing, BucketSummary, String>(
            fetch = { token -> page(prefix, token) },
            items = { listing -> listing.buckets },
            next = { listing -> listing.continuationToken?.takeIf(String::isNotEmpty) },
        )

    override fun toString(): String = "Buckets(${configuration.name})"

    private suspend fun page(prefix: String?, token: String?): Outcome<BucketListing, Failure> {
        val query = listOfNotNull(
            QueryParameter(name = MAX_BUCKETS, value = PAGE),
            prefix?.let { found -> QueryParameter(name = PREFIX, value = found) },
            token?.let { found -> QueryParameter(name = CONTINUATION, value = found) },
        )
        val request = Request(operation = "ListBuckets", method = Method.Get, safety = Safety.ReadOnly, query = query)
        return executor.decoded(request, BucketListing.serializer())
    }

    private fun regionOf(constraint: String): Outcome<Region, Failure> {
        val trimmed = constraint.trim()
        val name = Region.EuWest1.value.takeIf { trimmed == LEGACY_EUROPE } ?: trimmed.ifEmpty { Region.UsEast1.value }
        val region = Region.parseOrNull(name) ?: return Outcome.Failure(Failure.Malformed("S3 named no valid region"))
        return Outcome.Success(region)
    }

    private companion object {
        private const val OBJECT_LOCK: String = "x-amz-bucket-object-lock-enabled"
        private const val OWNERSHIP: String = "x-amz-object-ownership"
        private const val LOCATION: String = "location"
        private const val MAX_BUCKETS: String = "max-buckets"
        private const val PREFIX: String = "prefix"
        private const val CONTINUATION: String = "continuation-token"
    }
}

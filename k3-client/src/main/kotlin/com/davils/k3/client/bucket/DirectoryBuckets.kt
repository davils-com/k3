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
import com.davils.k3.client.internal.directory.Directories
import com.davils.k3.client.internal.directory.SessionCreation
import com.davils.k3.client.internal.engine.Pages
import com.davils.k3.client.internal.execution.Executor
import com.davils.k3.client.internal.execution.Request
import com.davils.k3.client.internal.execution.Safety
import com.davils.k3.core.contract.bucket.BucketSummary
import com.davils.k3.core.contract.bucket.DirectoryBucketListing
import com.davils.k3.core.failure.Failure
import com.davils.k3.core.model.BucketName
import com.davils.kore.core.outcome.Outcome
import kotlinx.coroutines.flow.Flow

/**
 * The directory buckets of S3 Express One Zone. Calls to the objects of a directory bucket go through
 * [com.davils.k3.client.Client.bucket] like any other; the client sends them to the zonal endpoint and signs them with
 * a session it creates and refreshes on its own, one per bucket, shortly before it expires.
 *
 * Every function is safe to call from several coroutines at once.
 *
 * @since 1.0.0
 */
public class DirectoryBuckets internal constructor(private val executor: Executor) {
    /**
     * Lists the directory buckets of the account in the region of the client, page by page as the flow is collected.
     *
     * @return the buckets; a failure ends the flow as its last element.
     * @since 1.0.0
     */
    public fun list(): Flow<Outcome<BucketSummary, Failure>> = Pages.of<DirectoryBucketListing, BucketSummary, String>(
        fetch = { token -> executor.decoded(listing(token), DirectoryBucketListing.serializer()) },
        items = { page -> page.buckets },
        next = { page -> page.continuationToken?.takeIf(String::isNotEmpty) },
    )

    /**
     * Creates a session of the directory bucket [name], for example to hand it to another process.
     *
     * @param name the bucket.
     * @param mode what the session may do.
     * @return the session, or the failure.
     * @since 1.0.0
     */
    public suspend fun session(name: BucketName, mode: SessionMode = SessionMode.ReadWrite): Outcome<Session, Failure> {
        if (!name.isDirectory) return Outcome.Failure(Failure.Refused(NO_DIRECTORY))
        return executor.run(SessionCreation.requestOf(name, mode), SessionCreation::sessionOf)
    }

    override fun toString(): String = "DirectoryBuckets"

    private fun listing(token: String?): Request = Request(
        operation = Directories.LIST,
        method = Method.Get,
        safety = Safety.ReadOnly,
        query = listOfNotNull(token?.let { found -> QueryParameter(name = "continuation-token", value = found) }),
    )

    private companion object {
        private const val NO_DIRECTORY: String = "only a directory bucket, whose name ends with --x-s3, has sessions"
    }
}

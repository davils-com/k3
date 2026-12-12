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

package com.davils.k3.client.fixture

import com.davils.k3.client.Client
import com.davils.k3.client.bucket.Bucket
import com.davils.k3.client.bucket.BucketCreation
import com.davils.k3.client.objects.ListEntry
import com.davils.k3.core.model.ObjectKey
import com.davils.k3.fixture.client.TestClients
import com.davils.k3.fixture.server.Servers
import kotlinx.io.bytestring.ByteString

internal suspend fun withBucket(creation: BucketCreation = BucketCreation(), test: suspend (Client, Bucket) -> Unit) {
    TestClients.plain(Servers.plain).use { client ->
        val name = TestClients.bucket()
        client.buckets.create(name, creation).value()
        test(client, client.bucket(name))
    }
}

internal suspend fun withClient(test: suspend (Client) -> Unit) {
    TestClients.plain(Servers.plain).use { client -> test(client) }
}

internal suspend fun Bucket.contentOf(key: ObjectKey): ByteString {
    val stored = objects.get(key).value()
    return stored.content
}

internal suspend fun Bucket.keys(): List<String> {
    val entries = objects.list().values()
    return entries.filterIsInstance<ListEntry.Object>().map { entry -> entry.summary.key.value }
}

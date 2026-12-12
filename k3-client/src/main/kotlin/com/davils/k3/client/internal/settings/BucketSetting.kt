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

package com.davils.k3.client.internal.settings

import com.davils.k3.auth.request.Method
import com.davils.k3.client.settings.RemovableSetting
import com.davils.k3.core.failure.Failure
import com.davils.kore.core.outcome.Outcome

internal class BucketSetting<T>(
    private val resource: SettingResource,
    private val codec: DocumentCodec<T>,
) : RemovableSetting<T> {
    override suspend fun get(): Outcome<T, Failure> = resource.read(resource.request(GET, Method.Get), codec)

    override suspend fun put(value: T): Outcome<Unit, Failure> = put(value, emptyMap())

    suspend fun put(value: T, headers: Map<String, String>): Outcome<Unit, Failure> =
        resource.write(request = resource.request(PUT, Method.Put), codec = codec, value = value, headers = headers)

    override suspend fun delete(): Outcome<Unit, Failure> = resource.remove(resource.request(DELETE, Method.Delete))

    override fun toString(): String = "BucketSetting($resource, $codec)"

    private companion object {
        private const val GET: String = "Get"
        private const val PUT: String = "Put"
        private const val DELETE: String = "Delete"
    }
}

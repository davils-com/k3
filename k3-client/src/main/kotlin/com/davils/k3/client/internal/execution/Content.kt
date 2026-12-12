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

import com.davils.k3.core.checksum.ChecksumAlgorithm
import kotlinx.coroutines.flow.Flow
import kotlinx.io.bytestring.ByteString

internal sealed interface Content {
    data object Empty : Content

    data class Bytes(val bytes: ByteString, val mediaType: String? = null) : Content

    data class Stream(
        val length: Long,
        val mediaType: String?,
        val checksum: ChecksumAlgorithm,
        val chunks: () -> Flow<ByteString>,
    ) : Content
}

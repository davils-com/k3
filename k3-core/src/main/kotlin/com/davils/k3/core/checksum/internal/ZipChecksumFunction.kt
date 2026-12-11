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

package com.davils.k3.core.checksum.internal

import java.nio.ByteBuffer
import java.util.zip.Checksum as ZipChecksum

private const val INT_BYTES: Int = 4

internal class ZipChecksumFunction(private val checksum: ZipChecksum) : ChecksumFunction {
    override fun update(bytes: ByteArray, offset: Int, length: Int) {
        checksum.update(bytes, offset, length)
    }

    override fun finish(): ByteArray {
        val buffer = ByteBuffer.allocate(INT_BYTES)
        buffer.putInt(checksum.value.toInt())
        return buffer.array()
    }
}

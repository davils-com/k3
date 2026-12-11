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

private const val POLYNOMIAL: Long = -0x6593_6cd6_53b4_364bL
private const val ALL_BITS: Long = -1L
private const val BYTE_MASK: Int = 0xFF
private const val TABLE_SIZE: Int = 256
private const val BITS: Int = 8
private const val LONG_BYTES: Int = 8

private val table: LongArray = LongArray(TABLE_SIZE) { index ->
    (0 until BITS).fold(index.toLong()) { crc, _ -> step(crc) }
}

private fun step(crc: Long): Long {
    val lowest = crc and 1L
    val mask = POLYNOMIAL and -lowest
    return crc ushr 1 xor mask
}

internal class Crc64NvmeFunction : ChecksumFunction {
    private var crc: Long = ALL_BITS

    override fun update(bytes: ByteArray, offset: Int, length: Int) {
        for (index in offset until offset + length) {
            val mixed = crc.toInt() xor bytes[index].toInt()
            crc = table[mixed and BYTE_MASK] xor (crc ushr BITS)
        }
    }

    override fun finish(): ByteArray {
        val buffer = ByteBuffer.allocate(LONG_BYTES)
        buffer.putLong(crc xor ALL_BITS)
        return buffer.array()
    }
}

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

package com.davils.k3.transfer

import com.davils.k3.transfer.internal.Descriptions

/**
 * How far a transfer has come.
 *
 * @property transferredBytes the bytes that travelled so far.
 * @property totalBytes the bytes of the whole transfer, or `null` while they are unknown.
 * @property completedParts the parts, or the files of a directory, that travelled so far.
 * @property totalParts the parts, or the files of a directory, of the whole transfer, or `null` while unknown.
 * @property isDone whether the transfer ended, successfully or not.
 * @since 1.0.0
 */
public class TransferProgress internal constructor(
    public val transferredBytes: Long,
    public val totalBytes: Long?,
    public val completedParts: Int,
    public val totalParts: Int?,
    public val isDone: Boolean,
) {
    private val identity: List<Any?> get() = listOf(transferredBytes, totalBytes, completedParts, totalParts, isDone)

    internal fun planned(bytes: Long?, parts: Int?): TransferProgress = TransferProgress(
        transferredBytes = transferredBytes,
        totalBytes = bytes,
        completedParts = completedParts,
        totalParts = parts,
        isDone = isDone,
    )

    internal fun advanced(bytes: Long): TransferProgress = TransferProgress(
        transferredBytes = transferredBytes + bytes,
        totalBytes = totalBytes,
        completedParts = completedParts + 1,
        totalParts = totalParts,
        isDone = isDone,
    )

    internal fun done(): TransferProgress = TransferProgress(
        transferredBytes = transferredBytes,
        totalBytes = totalBytes,
        completedParts = completedParts,
        totalParts = totalParts,
        isDone = true,
    )

    override fun equals(other: Any?): Boolean = other is TransferProgress && other.identity == identity

    override fun hashCode(): Int = identity.hashCode()

    override fun toString(): String = Descriptions.describe(
        "TransferProgress",
        "transferredBytes" to transferredBytes,
        "totalBytes" to totalBytes,
        "completedParts" to completedParts,
        "totalParts" to totalParts,
        "isDone" to isDone,
    )
}

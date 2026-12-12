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

import com.davils.katalog.core.FileSystem
import com.davils.katalog.core.path.Path
import kotlinx.coroutines.flow.Flow
import kotlinx.io.bytestring.ByteString

/**
 * Where an upload reads its content from.
 *
 * @since 1.0.0
 */
public sealed interface TransferSource {
    /**
     * Content already in memory.
     *
     * @property bytes the content.
     * @since 1.0.0
     */
    public class Bytes(public val bytes: ByteString) : TransferSource {
        private val identity: List<Any> get() = listOf(bytes)

        override fun equals(other: Any?): Boolean = other is Bytes && other.identity == identity

        override fun hashCode(): Int = identity.hashCode()

        override fun toString(): String = "TransferSource.Bytes(size=${bytes.size})"
    }

    /**
     * Content of unknown length, collected once and cut into parts as it arrives; it cannot be resumed.
     *
     * @property chunks the content.
     * @since 1.0.0
     */
    public class Chunks(public val chunks: Flow<ByteString>) : TransferSource {
        private val identity: List<Any> get() = listOf(chunks)

        override fun equals(other: Any?): Boolean = other is Chunks && other.identity == identity

        override fun hashCode(): Int = identity.hashCode()

        override fun toString(): String = "TransferSource.Chunks"
    }

    /**
     * A file, read part by part through katalog; a file that changes while it is read fails the upload.
     *
     * @property fileSystem the file system.
     * @property path the file.
     * @since 1.0.0
     */
    public class File(public val fileSystem: FileSystem, public val path: Path) : TransferSource {
        private val identity: List<Any> get() = listOf(fileSystem, path)

        override fun equals(other: Any?): Boolean = other is File && other.identity == identity

        override fun hashCode(): Int = identity.hashCode()

        override fun toString(): String = "TransferSource.File"
    }
}

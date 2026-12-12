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
import kotlinx.io.bytestring.ByteString

/**
 * Where a download writes its content to.
 *
 * Every full-object checksum of the object is verified before the last chunk reaches the target.
 *
 * @since 1.0.0
 */
public sealed interface TransferTarget {
    /**
     * A file, written through katalog as atomically as its provider allows, so a failed download leaves the old
     * content in place; the whole download must end within the timeout of the mount of the file.
     *
     * @property fileSystem the file system.
     * @property path the file.
     * @since 1.0.0
     */
    public class File(public val fileSystem: FileSystem, public val path: Path) : TransferTarget {
        private val identity: List<Any> get() = listOf(fileSystem, path)

        override fun equals(other: Any?): Boolean = other is File && other.identity == identity

        override fun hashCode(): Int = identity.hashCode()

        override fun toString(): String = "TransferTarget.File"
    }

    /**
     * Code that consumes the content in order, one chunk at a time.
     *
     * @property consume consumes a chunk.
     * @since 1.0.0
     */
    public class Sink(public val consume: suspend (ByteString) -> Unit) : TransferTarget {
        private val identity: List<Any> get() = listOf(consume)

        override fun equals(other: Any?): Boolean = other is Sink && other.identity == identity

        override fun hashCode(): Int = identity.hashCode()

        override fun toString(): String = "TransferTarget.Sink"
    }
}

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

/**
 * A directory of a katalog file system that a transfer reads or writes.
 *
 * @property fileSystem the file system.
 * @property path the directory.
 * @since 1.0.0
 */
public class TransferDirectory(public val fileSystem: FileSystem, public val path: Path) {
    private val identity: List<Any> get() = listOf(fileSystem, path)

    override fun equals(other: Any?): Boolean = other is TransferDirectory && other.identity == identity

    override fun hashCode(): Int = identity.hashCode()

    override fun toString(): String = "TransferDirectory"
}

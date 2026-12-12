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

package com.davils.k3.client.objects

import kotlinx.io.bytestring.ByteString

/**
 * An object read whole: its head and its content.
 *
 * @property head the head.
 * @property content the content, or the part of it the read asked for.
 * @since 1.0.0
 */
public class StoredObject(public val head: ObjectHead, public val content: ByteString) {
    private val identity: List<Any?> get() = listOf(head, content)

    override fun equals(other: Any?): Boolean = other is StoredObject && other.identity == identity

    override fun hashCode(): Int = identity.hashCode()

    override fun toString(): String = "StoredObject($head, length=${content.size})"
}

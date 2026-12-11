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

@file:OptIn(DavilsInternal::class)

package com.davils.k3.auth.post

import com.davils.kore.core.annotation.DavilsInternal
import com.davils.kore.core.collection.immutableMap

/**
 * A signed browser upload: the URL the form posts to and the fields it must carry, the file last. The fields hold the
 * signature, so `toString` shows only their names.
 *
 * @property url the URL of the bucket.
 * @since 1.0.0
 */
public class PostForm internal constructor(public val url: String, fields: Map<String, String>) {
    /**
     * The fields of the form.
     *
     * @since 1.0.0
     */
    public val fields: Map<String, String> = fields.immutableMap()

    override fun toString(): String = "PostForm(fields=${fields.keys})"
}

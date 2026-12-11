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

package com.davils.k3.auth.post

import com.davils.k3.core.model.BucketName
import com.davils.k3.core.model.ObjectKey
import com.davils.kore.core.annotation.DavilsDsl
import kotlin.time.Instant

private const val BUCKET: String = "bucket"
private const val KEY: String = "key"

/**
 * Builds a [PostPolicy]; see [postPolicy].
 *
 * @since 1.0.0
 */
@DavilsDsl
public class PostPolicyBuilder internal constructor(private val expiration: Instant) {
    private val conditions: MutableList<PostCondition> = mutableListOf()

    /**
     * The form must post to [name].
     *
     * @param name the bucket.
     * @since 1.0.0
     */
    public fun bucket(name: BucketName) {
        conditions += PostCondition.Exactly(field = BUCKET, value = name.value)
    }

    /**
     * The form must upload to [key].
     *
     * @param key the key.
     * @since 1.0.0
     */
    public fun key(key: ObjectKey) {
        conditions += PostCondition.Exactly(field = KEY, value = key.value)
    }

    /**
     * The form must upload to a key that starts with [prefix].
     *
     * @param prefix the prefix.
     * @since 1.0.0
     */
    public fun keyStartsWith(prefix: String) {
        conditions += PostCondition.StartsWith(field = KEY, prefix = prefix)
    }

    /**
     * The field [field] must be [value].
     *
     * @param field the field.
     * @param value the value.
     * @since 1.0.0
     */
    public fun exactly(field: String, value: String) {
        conditions += PostCondition.Exactly(field = field, value = value)
    }

    /**
     * The field [field] must start with [prefix].
     *
     * @param field the field.
     * @param prefix the prefix.
     * @since 1.0.0
     */
    public fun startsWith(field: String, prefix: String) {
        conditions += PostCondition.StartsWith(field = field, prefix = prefix)
    }

    /**
     * The uploaded file must be within [range] bytes.
     *
     * @param range the allowed lengths.
     * @throws IllegalArgumentException if [range] starts below 0 or is empty.
     * @since 1.0.0
     */
    public fun contentLength(range: LongRange) {
        conditions += PostCondition.ContentLength(minimum = range.first, maximum = range.last)
    }

    internal fun build(): PostPolicy = PostPolicy(expiration, conditions.toList())
}

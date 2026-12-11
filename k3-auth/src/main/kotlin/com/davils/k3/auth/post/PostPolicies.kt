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

import kotlin.time.Instant

/**
 * Builds the policy of a browser upload that expires at [expiration].
 *
 * @param expiration when S3 stops accepting the form.
 * @param configure the conditions.
 * @return the policy.
 * @since 1.0.0
 */
public fun postPolicy(expiration: Instant, configure: PostPolicyBuilder.() -> Unit): PostPolicy {
    val builder = PostPolicyBuilder(expiration)
    builder.configure()
    return builder.build()
}

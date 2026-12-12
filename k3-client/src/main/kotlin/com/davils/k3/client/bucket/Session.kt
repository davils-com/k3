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

package com.davils.k3.client.bucket

import com.davils.k3.client.internal.Descriptions
import com.davils.krypt.core.SecretText
import kotlin.time.Instant

/**
 * A session of a directory bucket of S3 Express One Zone: credentials that sign the calls to the objects of that bucket
 * until they expire.
 *
 * The client creates and refreshes sessions on its own; a caller needs one only to hand it to another process.
 * Neither secret ever appears in [toString].
 *
 * @property accessKeyId the access key id of the session.
 * @property secretAccessKey the secret key of the session.
 * @property token the token of the session, sent as `x-amz-s3session-token`.
 * @property expiration when the session ends.
 * @since 1.0.0
 */
public class Session internal constructor(
    public val accessKeyId: String,
    public val secretAccessKey: SecretText,
    public val token: SecretText,
    public val expiration: Instant,
) {
    override fun toString(): String =
        Descriptions.describe("Session", "accessKeyId" to accessKeyId, "expiration" to expiration)
}

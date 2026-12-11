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

package com.davils.k3.auth.credentials

import com.davils.kore.core.annotation.DavilsInternal
import com.davils.kore.core.text.SafeText
import com.davils.krypt.core.SecretText
import kotlin.time.Duration
import kotlin.time.Instant

private const val MAX_ACCESS_KEY_LENGTH: Int = 128

/**
 * The credentials that sign requests: an access key id, its secret and, for temporary credentials, a session token
 * and the moment they expire. The secret and the token stay krypt secrets, copied when the credentials are made, and
 * `toString` shows neither.
 *
 * @property accessKeyId the access key id, which is not secret.
 * @property secretAccessKey the secret access key.
 * @property sessionToken the session token of temporary credentials, or `null` for long-term credentials.
 * @property expiration when the credentials expire, or `null` if they never do.
 * @since 1.0.0
 */
public class Credentials private constructor(
    public val accessKeyId: String,
    public val secretAccessKey: SecretText,
    public val sessionToken: SecretText?,
    public val expiration: Instant?,
) {
    /**
     * Whether these credentials have expired at [instant], or will within [margin].
     *
     * @param instant the moment to check.
     * @param margin how long before the expiration the credentials count as expired already.
     * @return `true` if the credentials expire at or before [instant] plus [margin]; never for credentials without an
     *   expiration.
     * @since 1.0.0
     */
    public fun isExpiredAt(instant: Instant, margin: Duration = Duration.ZERO): Boolean {
        val expires = expiration ?: return false
        return instant + margin >= expires
    }

    @OptIn(DavilsInternal::class)
    override fun toString(): String =
        "Credentials(accessKeyId=${SafeText.text(accessKeyId)}, secret=${SafeText.REDACTED}, " +
            "expiration=${expiration ?: NEVER})"

    /**
     * Making of credentials.
     *
     * @since 1.0.0
     */
    public companion object {
        private const val NEVER: String = "never"

        /**
         * Credentials of [accessKeyId] and [secretAccessKey]; the secrets are copied, so the caller may destroy its
         * own.
         *
         * @param accessKeyId the access key id.
         * @param secretAccessKey the secret access key.
         * @param sessionToken the session token of temporary credentials, or `null`.
         * @param expiration when temporary credentials expire, or `null`.
         * @return the credentials, or `null` if [accessKeyId] is blank, longer than 128 characters or holds a control
         *   character, or a secret is empty or destroyed.
         * @since 1.0.0
         */
        public fun ofOrNull(
            accessKeyId: String,
            secretAccessKey: SecretText,
            sessionToken: SecretText? = null,
            expiration: Instant? = null,
        ): Credentials? {
            val isKeyShaped = accessKeyId.length <= MAX_ACCESS_KEY_LENGTH && accessKeyId.isNotBlank()
            val isKeyValid = isKeyShaped && accessKeyId.none(Char::isISOControl)
            val isTokenValid = sessionToken?.let(::isUsable) != false
            if (!isKeyValid || !isUsable(secretAccessKey) || !isTokenValid) return null
            return Credentials(
                accessKeyId = accessKeyId,
                secretAccessKey = copyOf(secretAccessKey),
                sessionToken = sessionToken?.let(::copyOf),
                expiration = expiration,
            )
        }

        private fun isUsable(secret: SecretText): Boolean = !secret.isDestroyed && secret.length > 0

        private fun copyOf(secret: SecretText): SecretText = secret.reveal(SecretText::copyOf)
    }
}

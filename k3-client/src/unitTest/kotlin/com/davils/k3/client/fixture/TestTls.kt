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

package com.davils.k3.client.fixture

import com.davils.kore.core.outcome.getOrNull
import com.davils.krypt.authority.CertificateAuthority
import com.davils.krypt.core.algorithm.KeyType
import com.davils.krypt.keystore.Identities
import com.davils.krypt.primitive.Crypto
import com.davils.krypt.tls.TlsConfigurationBuilder
import com.davils.krypt.tls.TlsContext
import com.davils.krypt.tls.TlsRole
import com.davils.krypt.tls.tls
import com.davils.krypt.tls.trust.RevocationMode
import com.davils.krypt.x509.name.distinguishedName
import com.davils.krypt.x509.path.TrustAnchor
import io.kotest.matchers.nulls.shouldNotBeNull
import kotlin.time.Duration.Companion.days

internal suspend fun tlsContext(
    role: TlsRole = TlsRole.Client,
    isSystemIncluded: Boolean = false,
    configure: TlsConfigurationBuilder.() -> Unit = {},
): TlsContext {
    val crypto = Crypto()
    val pair = crypto.keys.generate(KeyType.P256)
    val root = CertificateAuthority.createRoot(
        crypto = crypto,
        signer = crypto.signatures.signer(pair.privateKey),
        subject = distinguishedName { commonName("k3-test-root") },
        validity = 2.days,
    )
    val issued = Identities(crypto).of(pair.privateKey, listOf(root))
    val identity = issued.getOrNull().shouldNotBeNull()
    val configuration = tls(role, crypto) {
        identities = listOfNotNull(identity.takeIf { role == TlsRole.Server })
        trust {
            anchors = listOf(TrustAnchor.of(root))
            revocation = RevocationMode.Off
            this.isSystemIncluded = isSystemIncluded
        }
        configure()
    }
    return TlsContext(configuration)
}

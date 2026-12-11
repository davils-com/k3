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

@file:OptIn(LegacyCryptography::class, DavilsInternal::class)

package com.davils.k3.core.checksum.internal

import com.davils.kore.core.annotation.DavilsInternal
import com.davils.kore.core.annotation.DavilsPlatformBinding
import com.davils.krypt.core.LegacyCryptography
import com.davils.krypt.core.algorithm.DigestAlgorithm
import com.davils.krypt.core.environment
import com.davils.krypt.core.policy.AlgorithmUse
import com.davils.krypt.core.policy.cryptoPolicy
import com.davils.krypt.primitive.Crypto
import com.davils.krypt.primitive.hash.Digester

@DavilsPlatformBinding
internal object Digesting {
    private val crypto: Crypto = Crypto(
        environment {
            policy = cryptoPolicy {
                acceptLegacy(DigestAlgorithm.Sha1, DigestAlgorithm.Md5)
            }
        },
    )

    fun digester(algorithm: DigestAlgorithm): Digester {
        val use = AlgorithmUse.Verify.takeIf { algorithm.isLegacy } ?: AlgorithmUse.Protect
        return checkNotNull(crypto.digests.digester(algorithm, use)) { "The JVM hashes $algorithm incrementally" }
    }
}

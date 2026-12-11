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

@file:OptIn(LegacyCryptography::class)

package com.davils.k3.core.checksum

import com.davils.k3.core.checksum.internal.Digesting
import com.davils.krypt.core.LegacyCryptography
import com.davils.krypt.core.algorithm.DigestAlgorithm
import com.davils.krypt.core.encoding.Base64
import kotlinx.io.bytestring.ByteString

/**
 * The `Content-MD5` header, which S3 still requires on DeleteObjects and on the documents of bucket settings. MD5
 * protects only against accidental change; K3 computes it through a krypt policy that accepts it for that alone.
 *
 * @since 1.0.0
 */
public object ContentMd5 {
    /**
     * The name of the header.
     *
     * @since 1.0.0
     */
    public const val HEADER: String = "Content-MD5"

    /**
     * The value of the header for [bytes]: the Base64 of their MD5.
     *
     * @param bytes the body.
     * @return the value.
     * @since 1.0.0
     */
    public fun of(bytes: ByteString): String {
        val digester = Digesting.digester(DigestAlgorithm.Md5)
        digester.update(bytes)
        return Base64.encode(digester.finish())
    }
}

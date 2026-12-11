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

package com.davils.k3.core.encoding

import com.davils.kore.core.annotation.DavilsInternal

private const val UNRESERVED: String = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789-._~"
private const val SLASH: Char = '/'
private const val BYTE_MASK: Int = 0xFF
private const val NIBBLE_BITS: Int = 4
private const val NIBBLE_MASK: Int = 0x0F
private const val PERCENT: Char = '%'
private const val HEX_DIGITS: String = "0123456789ABCDEF"

/**
 * The percent-encoding of AWS Signature Version 4: every byte of the UTF-8 form of a text except the unreserved
 * characters of RFC 3986 becomes `%` and two upper case hex digits. Shared by the modules of K3.
 *
 * @since 1.0.0
 */
@DavilsInternal
public object UriEncoding {
    /**
     * Encodes [text] as one component of a URI, such as a query parameter, a slash included.
     *
     * @param text the text.
     * @return the encoded text.
     * @since 1.0.0
     */
    public fun component(text: String): String = encoded(text = text, isSlashKept = false)

    /**
     * Encodes [text] as a path of a URI, such as an object key, keeping every slash.
     *
     * @param text the text.
     * @return the encoded text.
     * @since 1.0.0
     */
    public fun path(text: String): String = encoded(text = text, isSlashKept = true)

    private fun encoded(text: String, isSlashKept: Boolean): String {
        val bytes = text.encodeToByteArray()
        val output = StringBuilder(bytes.size)
        bytes.forEach { byte -> append(output = output, code = byte.toInt() and BYTE_MASK, isSlashKept = isSlashKept) }
        return output.toString()
    }

    private fun append(output: StringBuilder, code: Int, isSlashKept: Boolean) {
        val character = code.toChar()
        val isKeptSlash = isSlashKept && character == SLASH
        val isKept = character in UNRESERVED || isKeptSlash
        if (isKept) {
            output.append(character)
            return
        }
        output.append(PERCENT)
        output.append(HEX_DIGITS[code shr NIBBLE_BITS])
        output.append(HEX_DIGITS[code and NIBBLE_MASK])
    }
}

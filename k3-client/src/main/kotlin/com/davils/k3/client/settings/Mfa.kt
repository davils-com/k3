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

package com.davils.k3.client.settings

import com.davils.krypt.core.SecretText

/**
 * A device of multi-factor authentication and one of its codes, which S3 asks for to change MFA delete.
 *
 * @property serialNumber the serial number or ARN of the device.
 * @property code the code the device shows; it never appears in [toString].
 * @throws IllegalArgumentException if [serialNumber] is blank or contains whitespace.
 * @since 1.0.0
 */
public class Mfa(public val serialNumber: String, public val code: SecretText) {
    init {
        require(serialNumber.isNotBlank() && serialNumber.none(Char::isWhitespace)) {
            "A multi-factor device names its serial number without whitespace"
        }
    }

    override fun toString(): String = "Mfa(serialNumber=$serialNumber)"
}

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

package com.davils.k3.client.internal.settings

import com.davils.k3.client.settings.Mfa
import com.davils.k3.client.settings.Setting
import com.davils.k3.client.settings.VersioningSetting
import com.davils.k3.core.contract.versioning.VersioningConfiguration
import com.davils.k3.core.failure.Failure
import com.davils.kore.core.outcome.Outcome

internal class VersioningBucketSetting(private val setting: BucketSetting<VersioningConfiguration>) :
    VersioningSetting,
    Setting<VersioningConfiguration> by setting {
    override suspend fun put(value: VersioningConfiguration, mfa: Mfa): Outcome<Unit, Failure> {
        val code = mfa.code.reveal { characters -> String(characters) }
        return setting.put(value, mapOf(MFA to "${mfa.serialNumber} $code"))
    }

    override fun toString(): String = "VersioningBucketSetting($setting)"

    private companion object {
        private const val MFA: String = "x-amz-mfa"
    }
}

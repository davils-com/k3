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

plugins {
    id("k3.jvm-library")
    id("k3.serialization")
}

kreate {
    project {
        description = "The foundation of K3: the S3 model, failures, endpoints, checksums, encryption and the " +
            "XML documents of every S3 operation."
    }
}

dependencies {
    api(libs.kore.core)
    api(libs.krypt.core)
    api(libs.kotlinx.io.bytestring)
    api(libs.konnect.core)
    api(libs.kotlinx.serialization.core)
    api(libs.kxml.serialization)
    implementation(libs.konnect.internet.protocol)
    implementation(libs.krypt.primitive)
    implementation(libs.kotlinx.serialization.json)
    constraints {
        api(libs.kontinuity.core)
        api(libs.kollect.core)
        api(libs.konfetti.core)
    }
}

val testConfigurations: Set<String> = setOf("unitTestImplementation", "integrationTestImplementation")

configurations.matching { configuration -> configuration.name in testConfigurations }.configureEach {
    dependencies.add(project.dependencies.create(libs.kotlinx.coroutines.test.get()))
}

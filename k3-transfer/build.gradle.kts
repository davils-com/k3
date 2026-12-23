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
}

kreate {
    project {
        description = "The transfers of K3: parallel and resumable uploads, downloads and copies of objects, files " +
            "and directories through katalog, with progress and checkpoints."
    }
}

dependencies {
    api(project(":k3-client"))
    api(libs.katalog.core)
    api(libs.kore.kheck)
    api(libs.knot.failure)
    api(libs.knot.shutdown)
    implementation(libs.kontinuity.bulkhead)
    implementation(libs.kontinuity.retry)
    api(libs.kotlinx.coroutines.core)
    implementation(libs.kotlinx.io.core)
    implementation(libs.kotlinx.serialization.json)
}

val testConfigurations: Set<String> = setOf("unitTestImplementation", "integrationTestImplementation")

configurations.matching { configuration -> configuration.name in testConfigurations }.configureEach {
    dependencies.add(project.dependencies.create(libs.kotlinx.coroutines.test.get()))
}

configurations.matching { configuration -> configuration.name == "integrationTestImplementation" }.configureEach {
    dependencies.add(project.dependencies.project(mapOf("path" to ":k3-fixture")))
}

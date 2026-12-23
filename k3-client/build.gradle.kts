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
        description = "The client of K3: configuration, the transport through kapi, buckets, objects, multipart " +
            "uploads and presigning, with resilience through kontinuity, logging through kore-kheck and the drain " +
            "and shutdown of Knot."
    }
}

dependencies {
    api(project(":k3-core"))
    api(project(":k3-auth"))
    api(libs.kapi.runtime.core)
    api(libs.kapi.runtime.client)
    api(libs.kontinuity.policy)
    api(libs.knot.shutdown)
    api(libs.knot.environment)
    api(libs.kore.kheck)
    api(libs.kollect.core)
    api(libs.konfetti.core)
    api(libs.krypt.tls)
    api(libs.kotlinx.coroutines.core)
    api(libs.kotlinx.datetime)
    implementation(libs.konnect.internet.protocol)
    implementation(libs.ktor.client.core)
    implementation(libs.ktor.client.java)
    implementation(libs.kotlinx.serialization.json)

    constraints {
        implementation(libs.katalog.files)
    }
}

val testConfigurations: Set<String> = setOf("unitTestImplementation", "integrationTestImplementation")

configurations.matching { configuration -> configuration.name in testConfigurations }.configureEach {
    dependencies.add(project.dependencies.create(libs.kotlinx.coroutines.test.get()))
    dependencies.add(project.dependencies.create(libs.knot.testing.get()))
    dependencies.add(project.dependencies.create(libs.ktor.client.mock.get()))
    dependencies.add(project.dependencies.create(libs.krypt.authority.get()))
}

configurations.matching { configuration -> configuration.name == "integrationTestImplementation" }.configureEach {
    dependencies.add(project.dependencies.project(mapOf("path" to ":k3-fixture")))
}

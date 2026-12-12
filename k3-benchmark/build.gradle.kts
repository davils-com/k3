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
    id("k3.benchmark")
}

kreate {
    project {
        description = "Throughput benchmarks of K3, the S3 library of Davils, measured with JMH on the JVM: the " +
            "checksums of S3, Signature Version 4 for headers, presigned URLs and aws-chunked bodies, and the XML of " +
            "listings. Never published."
    }
}

val benchmarkDependencies: List<String> = listOf(":k3-core", ":k3-auth")

configurations.matching { configuration -> configuration.name == "implementation" }.configureEach {
    benchmarkDependencies.forEach { path -> dependencies.add(project.dependencies.project(mapOf("path" to path))) }
    dependencies.add(project.dependencies.create(libs.kotlinx.coroutines.core.get()))
}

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
package com.davils.k3.fixture.server

import com.davils.k3.fixture.pki.ServerMaterial
import org.testcontainers.containers.GenericContainer
import org.testcontainers.containers.wait.strategy.HttpWaitStrategy
import org.testcontainers.containers.wait.strategy.Wait
import org.testcontainers.images.builder.Transferable
import org.testcontainers.utility.DockerImageName

private const val READABLE: Int = 0b110_100_100

public class RustFsContainer(material: ServerMaterial? = null) :
    GenericContainer<RustFsContainer>(DockerImageName.parse(IMAGE)) {
    init {
        withExposedPorts(PORT)
        withEnv("RUSTFS_ACCESS_KEY", ACCESS_KEY)
        withEnv("RUSTFS_SECRET_KEY", SECRET_KEY)
        withEnv("RUSTFS_VOLUMES", "/data")
        withEnv("RUSTFS_ADDRESS", ":$PORT")
        withEnv("RUSTFS_CONSOLE_ENABLE", "false")
        val health: HttpWaitStrategy = Wait.forHttp("/health").forPort(PORT)
        material?.let { found -> secured(found) }
        waitingFor(material?.let { health.usingTls().allowInsecure() } ?: health)
    }

    private fun secured(material: ServerMaterial) {
        withCopyToContainer(Transferable.of(material.chain.encodeToByteArray(), READABLE), "$TLS/rustfs_cert.pem")
        withCopyToContainer(Transferable.of(material.key.encodeToByteArray(), READABLE), "$TLS/rustfs_key.pem")
        withEnv("RUSTFS_TLS_PATH", TLS)
    }

    public companion object {
        public const val IMAGE: String =
            "rustfs/rustfs:1.0.4@sha256:ed9210d6411d77ffceb70d94b964a3cb7d225983368bc25bebe01e995293dcc2"
        public const val PORT: Int = 9000
        public const val ACCESS_KEY: String = "k3-access"
        public const val SECRET_KEY: String = "k3-integration-secret"
        private const val TLS: String = "/tmp/tls"
    }
}

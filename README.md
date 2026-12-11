# k3

The S3 client of Davils for critical infrastructure, in Kotlin on the JVM. It is built on
[Kore](https://github.com/davils-com/kore), [krypt](https://github.com/davils-com/krypt),
[kxml](https://github.com/davils-com/kxml), [kapi](https://github.com/davils-com/kapi),
[kontinuity](https://github.com/davils-com/kontinuity), [Knot](https://github.com/davils-com/knot),
[Konnect](https://github.com/davils-com/konnect), [kollect](https://github.com/davils-com/kollect),
[konfetti](https://github.com/davils-com/konfetti) and [katalog](https://github.com/davils-com/katalog).

| Module | Artifact | What it holds |
|---|---|---|
| `k3-core` | `com.davils:k3-core` | The S3 model, failures and error codes, checksums and the percent-encoding of Signature Version 4 |
| `k3-auth` | `com.davils:k3-auth` | Credentials, AWS Signature Version 4 and 4a, presigning and POST policies |
| `k3-client` | `com.davils:k3-client` | The client for every S3 operation, with resilience, logging, telemetry, health and shutdown |
| `k3-transfer` | `com.davils:k3-transfer` | Parallel, resumable transfers of objects, files and directories |
| `k3-bom` | `com.davils:k3-bom` | One version for every module |

Every module requires JDK 25 and Kotlin 2.4 or newer.

## Installation

```kotlin
repositories {
    exclusiveContent {
        forRepository { maven("https://repo.davils.com/releases") }
        filter { includeGroupAndSubgroups("com.davils") }
    }
    mavenCentral()
}

dependencies {
    implementation(platform("com.davils:k3-bom:1.0.0"))
    implementation("com.davils:k3-core")
}
```

## Security

See [SECURITY.md](SECURITY.md) for the threat model and how to report a vulnerability.

## License

Apache License 2.0, see [LICENSE](LICENSE) and [NOTICE](NOTICE).

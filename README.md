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

K3 is published to the Davils repository, not to Maven Central. Declare it for the `com.davils` group only:

```kotlin
// settings.gradle.kts
dependencyResolutionManagement {
    repositories {
        exclusiveContent {
            forRepository { maven("https://repo.davils.com/releases") }
            filter { includeGroupAndSubgroups("com.davils") }
        }
        mavenCentral()
    }
}
```

```kotlin
// build.gradle.kts
dependencies {
    implementation(platform("com.davils:k3-bom:1.0.0"))
    implementation("com.davils:k3-client")
    implementation("com.davils:k3-transfer")
}
```

## A client

A client is described once and validated as a whole. TLS needs a client `TlsContext` of krypt, which also holds the
trust anchors; K3 never reads the trust store of the JDK or a file. Plain `http` is refused unless it is allowed, and
then only for loopback addresses unless remote plain HTTP is allowed as well.

```kotlin
val client = client {
    region = Region.EuCentral1
    endpoint = Endpoint.parse("https://s3.eu-central-1.amazonaws.com")
    credentials = cachedCredentials(environmentCredentials())
    tls = clientContext
    logger = kheckLogger
    resilience {
        attempts = 4
        callTimeout = 30.seconds
        circuitBreaker = breakerConfig
    }
}
```

`environment()` takes the region, the endpoint and the credentials from `AWS_REGION`, `AWS_ENDPOINT_URL_S3` and the
`AWS_ACCESS_KEY_ID` family through knot. Credentials of a role come from `assumeRole { }` through STS, of an EC2
instance from `instanceCredentials { }` through IMDSv2, and of ECS and EKS Pod Identity from `containerCredentials { }`.
Secrets stay krypt `SecretText` and appear in no log, event, span or `toString`.

### Key exchange

krypt offers only hybrid post-quantum groups by default, such as `X25519MLKEM768`, and K3 never adds a classical one:
a server that supports none of them is refused, and the call ends as `Failure.Tls`. The HTTP client of the JDK drops
the groups and signature schemes it is given, so K3 enforces those of the `TlsContext` on every connection itself.

Enable a hybrid group on the server or on the proxy in front of it. Where that is not possible, the application names
the classical groups in the context of that endpoint, after the hybrid one:

```kotlin
val clientContext = TlsContext(
    tls(TlsRole.Client, crypto) {
        trust { anchors = listOf(root) }
        namedGroups = listOf(NamedGroup.X25519MlKem768, NamedGroup.X25519, NamedGroup.Secp256r1)
    },
)
```

A connection with a classical group can be recorded today and decrypted once a quantum computer breaks its exchange.

## Objects

Every operation returns an `Outcome` instead of throwing; a failure is a `Failure`, classified as transient,
permanent or uncertain, with the `ErrorCode` S3 answered.

```kotlin
val photos = client.bucket(BucketName.parse("photos"))

photos.objects.put(key, Body.Bytes(content, MediaType.parse("image/png")), PutOptions(metadata = metadata))

when (val found = photos.objects.get(key)) {
    is Outcome.Success -> render(found.value.content)
    is Outcome.Failure -> report(found.failure)
}

photos.objects.read(key) { head, chunks -> chunks.collect(sink::write) }
```

Every write carries a checksum, CRC32C by default, and a streamed body travels `aws-chunked` with a trailing checksum.
A streamed read is verified against the full-object checksum before its last byte reaches the caller. Idempotent and
read-only calls are retried through kontinuity; an unsafe call only when it provably never reached S3, and a streamed
body never. A retry waits as long as a `Retry-After` of S3 asks, bounded by `maxRetryAfter`, and `callTimeout` puts a
time limiter of kontinuity around a whole call with all its attempts.

The facets of a bucket hold tags, Object Lock, access control lists, the storage of objects with S3 Select and
restoration, multipart `uploads` and the `presigner`; `settings` holds versioning, lifecycle, replication, encryption,
policies, public access, CORS, websites, logging, notifications and the catalogs of analytics, inventory, metrics and
Intelligent-Tiering. Directory buckets of S3 Express One Zone and S3 Object Lambda are reached through the same client.

## Transfers

```kotlin
val transfers = transfer(client, scope) {
    partSize = 16L * 1024 * 1024
    concurrency = 8
    maxConcurrentParts = 32
    checkpoints = fileCheckpoints(fileSystem, Path.parse("file:///var/lib/app/checkpoints"))
    logger = kheckLogger
    failures = failureHandler
}

val job = transfers.upload(bucket, key, TransferSource.File(fileSystem, Path.parse("file:///data/backup.tar")))
job.progress.collect { progress -> show(progress.transferredBytes, progress.totalBytes) }
job.await()

transfers.downloadDirectory(bucket, "backup/", TransferDirectory(fileSystem, Path.parse("file:///restore")))
```

Uploads, downloads and copies run in parts in parallel. A bulkhead of kontinuity bounds the requests in flight across
every transfer, and with it the memory, and a retry of kontinuity repeats a part that arrived corrupted. A download is
pinned to the version and entity tag of its first answer and verified part by part and as a whole; a file is written
atomically through katalog. With checkpoints, a failed upload resumes and reuses only parts whose size and checksum
still match. Keys that would write outside a target directory are refused. K3 reaches files only through katalog.

Every expected failure is the `Outcome` of `job.await()`. A transfer runs in the background, so an exception of a sink,
a source or a checkpoint store could go unnoticed when nobody awaits the job. It is logged as an error and handed to
`failures`, a `FailureHandler` of knot, with the kind of the transfer, such as `s3-upload`, as its origin. The
application owns the handler and closes it. A multipart upload that failed and could not be aborted is logged as a
warning, because its parts stay in S3 and cost storage until it is; a lifecycle rule with
`AbortIncompleteMultipartUpload` removes them too.

## Shutdown and telemetry

```kotlin
shutdown(scope) {
    transfers(transfers)
    s3(client)
}
```

The shutdown plan of knot lets running transfers and calls finish before the client closes. The client logs through
kore-kheck without secrets, hands its kollect meter registry and tracer and its konfetti event bus to kapi and
kontinuity, which record every call, attempt and protection, and reports its health as a kollect `HealthIndicator`.

## Security

K3 treats everything the network answers as hostile: XML is read without document type declarations and within the
limits of kxml, answers are read within a limit, redirects are never followed and the credential endpoints of STS, IMDS
and containers are reached only through their own destinations. See [SECURITY.md](SECURITY.md) for the threat model and
how to report a vulnerability.

## License

Apache License 2.0, see [LICENSE](LICENSE) and [NOTICE](NOTICE).

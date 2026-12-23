# AGENTS.md

Binding rules for every agent and every person working in this repository. K3 is the S3 client of Davils: every
operation of the S3 API on buckets, objects, multipart uploads, object facets and bucket settings, presigned URLs and
browser POST policies, AWS Signature Version 4 and 4a, checksums from CRC32 to CRC64NVME, server-side encryption,
directory buckets and S3 Express sessions, Object Lambda, SelectObjectContent and parallel, resumable transfers of
files and directories, in Kotlin on the JVM. It is built on Kore, krypt, kxml, kapi, kontinuity, Knot, Konnect,
kollect, konfetti and katalog and follows their rules. It is published under the Apache License 2.0 and is built for
critical infrastructure, with security and correctness first.

## Repository

| Module | Artifact | Purpose |
|---|---|---|
| `k3-core` | `com.davils:k3-core` | The S3 model: bucket names, object keys, regions, entity tags, part numbers, metadata, storage classes and the other values of S3, failures and error codes, endpoints and addressing, checksums, server-side encryption, the percent-encoding of S3 and the XML documents of every operation |
| `k3-auth` | `com.davils:k3-auth` | Credentials and their providers, AWS Signature Version 4 and 4a, presigned requests, chunked signing and browser POST policies |
| `k3-client` | `com.davils:k3-client` | The client: configuration, the transport through kapi, buckets, objects, multipart uploads, presigning, object facets, bucket settings, directory buckets, Object Lambda, the HTTP credential providers, resilience, telemetry, logging, health, drain and shutdown |
| `k3-transfer` | `com.davils:k3-transfer` | Parallel and resumable uploads, downloads and copies of objects, files and directories, with progress and checkpoints |
| `k3-fixture` | - | The one test harness of this repository: RustFS through Testcontainers with certificates issued in memory; never published |
| `k3-benchmark` | - | Throughput benchmarks with JMH; never published |
| `k3-bom` | `com.davils:k3-bom` | The bill of materials: one version for every published K3 module |
| `build-logic` | - | One convention plugin per Kreate concern, composed by `k3.jvm-library` for a library module, `k3.fixture` for the harness, `k3.benchmark` for the benchmarks, `k3.bom` for the BOM and `k3.root` for the root project; they hold nothing but `plugins { }` and `kreate { }` |

`k3-core` builds on `kore-core`, `kore-kheck`, `krypt-core`, `kxml-serialization`, `kapi-runtime-core`,
`konnect-core` and `konnect-internet-protocol`. `k3-auth` adds `krypt-primitive` and `knot-environment`. `k3-client`
adds `kapi-runtime-client` with the Java engine of Ktor, `krypt-tls`, `kontinuity`, `knot-shutdown`, `kollect-core`
and `konfetti-core`. `k3-transfer` adds `katalog-core` and `knot-failure`. The functional reference is the S3 client of
an internal Davils project; it is ported onto the Davils libraries and hardened on the way.

**Logging through kore-kheck, resilience through kontinuity and the lifecycle and environment through Knot are part of
the core modules and never optional modules.** Every module that does work takes a `Logger` of `kore-kheck`, which is
`Logger.None` unless the application hands one in; the client runs every call through kontinuity; drain and the
coordinated shutdown of Knot and the `AWS_*` variables through the environment of Knot are part of `k3-client` and
`k3-auth`.

The root package of a module is `com.davils.k3.<module without k3- and without hyphens>`, such as
`com.davils.k3.core` or `com.davils.k3.client`. Its Java module, declared in `src/main/java/module-info.java`, has
the same name and exports only packages with public API, never an `internal` package.

Validation, violations, builders, outcomes, logging and the `Davils*` annotations come from Kore, secrets, digests,
MACs, signatures and TLS from krypt, XML from kxml, HTTP, dates, entity tags, ranges, preconditions and media types
from kapi, resilience from kontinuity, the environment and the shutdown from Knot, addresses and ports from Konnect,
meters, spans and health from kollect, events from konfetti and file systems from katalog. K3 never builds a second
one of these. What none of them offers, such as the percent-encoding rules of S3, CRC32C, CRC64NVME, the event stream
of SelectObjectContent and the signing algorithms of AWS, lives in K3.

## Targets

Every module is a plain JVM library on JDK 25, built with `k3.jvm-library`. Code lives in `src/main/kotlin`, tests in
`src/unitTest/kotlin` and, where they need a server, in `src/integrationTest/kotlin`.

## Verify

```bash
./gradlew check
```

Nothing is done until it is green. `check` compiles with warnings as errors (Kotlin with progressive mode and extra
warnings, javac with `-Xlint:all -Werror`), runs Detekt with type resolution, the Kreate rule set and `allRules` over
the main and the test sources, both test suites, Kover verification at 97 % of lines, branches and instructions, the
API and semver check, the license header check, the changelog check, every Trivy scan, the standards audit and the
Kreate assurance gate, which blocks on every finding. The gate reads OSV.dev and deps.dev and Trivy downloads its
database, so `check` needs the network. The integration tests start RustFS through Testcontainers and need a Docker
daemon; the Linux runner of the pipeline has one. The build runs on JDK 25;
`gradle/gradle-daemon-jvm.properties` pins the daemon to it and toolchains are never downloaded.

## Code rules

Enforced by Detekt with the Kreate rule set, the `libraries` rule set, `allRules` and warnings as errors, without a
baseline, for main and test sources alike. Build scripts and `build-logic` follow the same rules, although Detekt does
not analyse them.

- **License header first.** Every `.kt`, `.kts`, `.java`, `.properties` and YAML file starts with the Apache 2.0
  header, byte for byte as in the existing files; only the files Gradle generates in `gradle/` are exempt.
- **No comments.** No `//`, no `/* */` other than the license header. Names, types and tests carry the intent.
- **KDoc on public API only**, with `@param`, `@return`, `@throws` and `@since`, and never on internal or private
  declarations; protected members of public open or abstract classes are API and get KDoc. A new declaration gets the
  version it first ships in; existing `@since` values never change. KDoc states what a caller must know: behaviour on
  invalid input, the limits that apply, thread safety, what is retried and every security consideration.
- **No `else`.** Return early; a `when` over a sealed type or an enum is exhaustive without `else ->`. At most two
  `return` statements per function.
- **At most two chained calls.** Name intermediate results and computed conditions.
- **Named arguments** for every call with more than three arguments or with several arguments of one type.
- **One top-level type per file**, named after it; a file of functions is named after its role.
- **No package for a single file**, except the root package and `internal` packages.
- **No `!!`, no `lateinit`.** Model absence as a type or return early.
- **Explicit API.** Everything is `internal` unless a consumer needs it. API shared between the modules of K3 but not
  meant for consumers is public and carries `@DavilsInternal`.
- **Names.** No type, file, function or property carries the name of the library or of S3 as a prefix: `Client`,
  `BucketName` and `ObjectKey`, never `K3Client` or `S3ObjectKey`. The package says where a declaration comes from.
  Where a name meets a foreign type of the same name, the foreign type is imported with an alias. The ids of the
  Gradle plugins in `build-logic` keep their `k3.` prefix.
- **Immutable values.** Public types are immutable; public collections are built with `immutableList()` and the like.
- **No public `data class`.** Write a regular class with `equals`, `hashCode` and `toString`; `value class` stays
  allowed.
- **Explicit return types** on public functions with an expression body or a result; a block body that returns
  nothing omits `: Unit`.
- **Kotlin first**, Java only where Kotlin offers no equivalent. Atomics come from `kotlin.concurrent.atomics`,
  through a local `@OptIn(ExperimentalAtomicApi::class)`. Experimental Kotlin API never appears in a public signature.
- **Configuration is a DSL** on `ValidatingBuilder` of Kore with `@DavilsDsl`; every setter calls `checkOpen()`,
  every rule reports under the path of its property with a stable `ViolationCode` of `ViolationCodes`, and every
  problem of a configuration is reported at once.
- **Expected failures are values.** Every call that reaches S3 or a credentials endpoint returns an `Outcome` of Kore
  with a `Failure`; exceptions are left to programming errors and to failures of the code a caller hands in.
  `require`, `check` and `error` never guard input a caller cannot validate beforehand; such input is parsed with a
  `parseOrNull` or validated into an `Outcome`.
- **Foreign code is contained.** Every call into code a caller hands in, such as a credentials provider, a body, a
  consumer of a stream or a checkpoint store, runs inside `isolated` or `attempted` of Kore or calls
  `rethrowIfFatal()` first in its `catch`.
- **Nothing blocks.** Every operation that waits is a suspend function or a `Flow`. No `runBlocking`, no
  `Thread.sleep`, no blocking stream of the JDK.
- **Nothing global.** No mutable singletons, no static configuration, no threads or timers of the library's own:
  every coroutine runs in the scope the caller hands in. Recurring work, such as the refresh of credentials and of
  S3 Express sessions, is a coroutine of that scope.
- **Logging through kore-kheck.** Every module logs through the `Logger` of `kore-kheck` it was handed, with
  structured fields and a stable message per kind of record. Calls that succeed are never logged above `Debug`; a
  record that can repeat on every call is bounded. Events through konfetti, meters and spans through kollect and the
  health of kollect report the same facts to machines. Every call into the logger runs inside `isolated`: a logger
  that throws never fails a call.
- **No failure of a background transfer is swallowed.** `k3-transfer` logs an unexpected failure and hands it to the
  `FailureHandler` of Knot in its configuration, which the application owns and closes; expected failures stay the
  `Outcome` of the job. `k3-client` has no such option, because each of its failures reaches the caller. A multipart
  upload that could not be aborted is logged as a warning.

## Security rules

Everything a caller hands in and everything S3, a credentials endpoint or the network answers may come from an
attacker: endpoints, bucket names, object keys, metadata, XML and JSON documents, headers, error messages, redirects
and event streams. K3 is built so that a mistake of a caller fails closed.

- **Nothing is read from the file system and nothing is written to it outside katalog.** `k3-transfer` reads and
  writes files only through the katalog `FileSystem` the application hands in. No trust store or key store of the
  JDK, no system property and no environment variable outside the `environment` functions of `k3-auth` and
  `k3-client`, which read through the `Environment` of Knot the caller hands in.
- **TLS is on and verified.** Every connection to an `https` endpoint speaks TLS through a krypt `TlsContext` and
  checks the name of the server. A plain `http` endpoint needs an explicit opt-in, and is refused for every endpoint
  that is not a loopback address unless the application opts in to that as well.
- **The key exchange is never weakened.** The defaults of krypt offer only hybrid post-quantum groups, and K3 never
  adds a classical one. The HTTP client of the JDK drops the groups and signature schemes of its parameters, so it is
  given an `EngineContext`, whose engines keep those of the `TlsContext`, and never the `sslContext` of a
  `TlsContext` itself.
- **Algorithms are named.** Every digest and MAC names its algorithm, such as `DigestAlgorithm.Sha256`; the defaults of
  krypt are not those S3 and Signature Version 4 define.
- **Requests are never put together from text.** Every bucket name, object key, query parameter and header value is
  a typed value, validated on construction and percent-encoded by the rules of S3 and Signature Version 4. Every
  encoder has a property test that it round-trips and that no input escapes its component.
- **Answers are parsed within limits.** Every XML and JSON document is decoded through kxml and kotlinx-serialization
  within the `Limits` of the client: the size of an answer, of an error body, of an event and the depth of nesting.
  No document type, no external entity. Redirects are never followed; a region redirect re-signs the request for the
  region S3 named and is taken once.
- **Destinations are checked.** The credentials of the instance and container metadata endpoints and of STS are
  fetched only from the hosts their specification names or from hosts the application allows, through the
  destination policy of kapi.
- **Secrets stay secret.** A secret access key, a session token, a customer key and a web identity token are
  `SecretText` or `SecretBytes` of krypt, revealed for the shortest time signing needs and never kept as a `String`.
  No event, span, meter, log record, message or `toString` carries a secret, a signature, a presigned URL, metadata
  or the body of an object; untrusted text is shown only through `SafeText`.
- **Integrity is verified.** Every upload carries a checksum, CRC32C unless the caller chooses another one, and every
  download whose answer carries a full-object checksum is verified before the last byte reaches the caller; a
  mismatch is a failure, never a warning.
- **Limits before work.** Every input is checked against the `Limits` of its module before work that grows with it;
  nothing is truncated silently, and every limit is tested at the limit and one past it.
- **A retry never repeats what left the process.** Every operation declares its safety: read-only, idempotent or
  unsafe. An unsafe operation is retried only when it provably never reached the server; a failure whose result is
  unknown is never retried for it. A streamed body is never retried once a byte of it was consumed.
- **Secure randomness only.** No `java.util.Random`, `kotlin.random.Random` or `ThreadLocalRandom`.

## Tests

- Kotest `FunSpec` only, Kotest assertions only, no mocking library; fakes come from `k3-fixture` or the `fixture`
  folders of the tests.
- One `context` per behaviour or function; test names read as sentences.
- `src/unitTest/kotlin` is fast and isolated: no I/O, no network, no server. The client is tested through the mock
  engine of Ktor.
- `src/integrationTest/kotlin` runs against RustFS through `k3-fixture`, pinned by digest. A spec that needs Docker
  is guarded by it; the pipeline provides it on Linux and runs only `unitTest` on Windows and macOS.
- Signature Version 4 and 4a are tested against the published test vectors of AWS.
- A test lives in the package of the code it tests. A fixture lives in the `fixture` folder of the only subpackage
  that uses it, or in the shared `fixture` folder of the area; a `fixture` folder holds at least two files.
  `src/test` is rejected by the build.
- Property tests with adversarial generators for every parser, every encoder and every security invariant.
- Every change ships with its tests; a fixed weakness ships with a test that would have caught it.

## Build

- Every module applies exactly one plugin, `id("k3.jvm-library")`, `id("k3.fixture")`, `id("k3.benchmark")` or
  `id("k3.bom")`, and declares nothing but its description and its dependencies; a library whose code is serialized
  through generated serializers also applies `id("k3.serialization")`. Detekt, Kover, Kotest, Trivy, the compiler and
  publishing are configured only in `build-logic`, through Kreate.
- `build-logic` holds no Kotlin classes, no tasks of its own and no Gradle API calls beyond reading the version
  catalog. Every plugin in it configures one Kreate concern and applies `k3.base`:

  | Plugin | Configures |
  |---|---|
  | `k3.base` | The Kreate plugin, the group and the version |
  | `k3.dependency-locking` | Strict locking of every configuration |
  | `k3.git-hooks` | The Git hooks |
  | `k3.trivy` | Every Trivy scan |
  | `k3.assurance` | The assurance gate and its `ignore` rules |
  | `k3.standards` | The standards K3 follows, reviewed into `standards.lock` |
  | `k3.platform` | The JDK, the Kotlin compiler and the Java module name |
  | `k3.serialization` | The compiler plugin of kotlinx-serialization |
  | `k3.testing` | Kotest and the test suites |
  | `k3.integration-testing` | The integration test suite |
  | `k3.detekt` | Detekt and its reports |
  | `k3.coverage` | Kover and its verification |
  | `k3.api-validation` | The API dump and the semver check |
  | `k3.docs` | Dokka |
  | `k3.publish` | The POM, the release guard and the Davils repository |
  | `k3.archives` | The legal files and the manifest of every archive |
  | `k3.tool-classpaths` | The version floors on the class paths of the build tools |
  | `k3.benchmark` | JMH through kotlinx-benchmark and the regression check |
  | `k3.changelog` | The changelog check |
  | `k3.license-header` | The license header check |

- Dependencies are declared in `gradle/libs.versions.toml`. Libraries of JetBrains and of Davils may be added when
  they are needed; every other dependency needs the approval of a maintainer. kore-kheck, kontinuity and Knot are
  direct dependencies of the modules that need them and never optional modules.
- Only `repo.davils.com` serves `com.davils` and its subgroups, through `exclusiveContent`. Everything else comes from
  Maven Central, except the Gradle plugins only the Gradle Plugin Portal has. Nothing is ever resolved from
  `mavenLocal()`; a build of a Davils library installed with `kreateLocalPublish` is picked up through the settings
  plugin of Kreate, in the root build and in `build-logic`, on a developer machine only.
- After a dependency changes, refresh the locks and the verification metadata and review what changed:

  ```bash
  ./gradlew kreateResolveAndLockAll :build-logic:dependencies --write-locks --no-configuration-cache
  ```

  ```bash
  ./gradlew --write-verification-metadata pgp,sha256 --export-keys --no-configuration-cache check
  ```

- K3 is released only with released versions of Kreate and the Davils libraries. `gradle/verification-metadata.xml`
  trusts `com.davils` artifacts only by the signature of the Davils release key
  `36F578E8AD2D4391E0FA6C18154C625FAD370063` and by the one trust rule of Kreate local development for
  `-local-SNAPSHOT` builds, which `kreateLocalPublish` installs on a developer machine.
- A finding of the assurance gate that is a known, harmless property of a dependency gets an `ignore` rule in
  `build-logic/src/main/kotlin/k3.assurance.gradle.kts`, with a reason, the exact module and an expiry date no more
  than six months ahead. CRITICAL findings can never be ignored; a HIGH finding is ignored only with the approval of
  a maintainer, recorded with its date in the reason.

## Public API

The `api/*.api` dumps are the contract. `kreateApiCheck` fails on every unrecorded change and `kreateApiSemverCheck`
on a version that does not match it. A deliberate change is recorded with `./gradlew kreateApiDump` and gets a
`CHANGELOG.md` entry. A breaking change needs a major version and a commit marked as breaking. Deprecate before
removing: `@Deprecated` with a `ReplaceWith`, for at least one minor release.

## Releases

The version lives in `gradle.properties` and nowhere else. Every build without a release tag is a `-SNAPSHOT`. A
release is a tag without a `v`, such as `1.0.0`, that equals that version and sits on a commit of `main`. Snapshots go
to `https://repo.davils.com/snapshots`, releases to `https://repo.davils.com/releases`, and never to Maven Central.

## Git

Conventional Commits in English with the module as scope, such as `feat(core): ...`, `fix(client): ...` or
`test(fixture): ...`. Small commits, one concern each. Commit only when asked. Commits are signed. No
`Co-Authored-By` trailer and no other attribution to tools or AI assistants.

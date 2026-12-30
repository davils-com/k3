# Changelog

All notable changes to this project will be documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## 1.0.1 - 2026-12-30

### Security

- **A download whose connection broke no longer counts as whole.** `Objects.get` and `Objects.read` could return the
  first part of an object as a success when the connection ended inside the answer and S3 sent no full-object checksum,
  as for ranges and many objects uploaded in parts. Such an answer now always ends with `Failure.Transport`; `get` is
  retried, a streamed read is not. Downloads of `k3-transfer` compare the size of every range and were not affected.
  An answer that declares neither a length nor chunks, which S3 does not send, still cannot be told from a broken one.

### Changed

- **K3 builds on Kore 3.5.0, kapi 2.2.0, konfetti 2.1.2, kollect 3.1.0, kontinuity 3.1.0, Konnect 2.3.0, knot 4.0.1,
  krypt 2.1.1, kxml 1.1.1, katalog 2.0.2 and Kreate 5.12.2.**
- **`socketTimeout` is enforced.** A server that stays silent for longer, one minute by default, ends the call with a
  `Failure.Transport` that is a timeout. A request without a body waits for the head of its answer at most
  `connectTimeout` and `socketTimeout` together; until now only `requestTimeout` ended such a call.
- The integration tests run against RustFS 1.1.0, and the pipeline checks on Linux and Windows only.

### Fixed

- **An upload in parts is aborted when its transfer is cancelled while S3 starts it.** Its id was lost, and the upload
  stayed in S3 until a lifecycle rule removed it. The same holds for a copy in parts, for a transfer that is cancelled
  while its checkpoint is saved and for a `CheckpointStore` that throws.
- **`ObjectStorage.select` fails when the stream ends without its end event.** A selection cut between two messages
  passed for all of its records; it now ends with `Failure.Malformed`.

## 1.0.0 - 2026-12-23

### Added

- **`k3-core`, the S3 model.** Bucket names with the DNS and directory bucket rules of AWS, object keys of up to
  1024 bytes in UTF-8, regions, entity tags, versions, upload ids, part numbers and storage classes, all read through
  `parseOrNull` and shown through `SafeText`; `Failure` with `FailureClass` and the `ErrorCode`s of S3; checksums of
  CRC32, CRC32C, CRC64NVME, SHA-1 and SHA-256 with composite checksums of parts, verified against the check values of
  their specifications; `Content-MD5` through a krypt policy that accepts MD5 for integrity alone; the percent-encoding
  of AWS Signature Version 4.
- **Endpoints, metadata and encryption in `k3-core`.** `Endpoint` reads http and https URLs through the URI parser of
  kore, refuses user information, queries and fragments, and chooses virtual-hosted or path-style addressing per
  bucket, keeping IP addresses and `localhost` path-style; ports are konnect `Port`s. `Metadata` holds user metadata as
  tokens of HTTP within the 2048 bytes of S3 and shows only its keys. `Encryption` covers S3-managed keys, KMS,
  dual-layer KMS and customer keys of SSE-C, which stay krypt `SecretBytes`.
- **The XML documents of S3 in `k3-core`.** About 140 documents of every S3 operation, from listings to lifecycle,
  replication, inventory and S3 Select, read and written through kxml with unknown elements ignored, no document type
  declaration and the limits of kxml for untrusted input; open sets of S3 values such as `Permission`, `RuleStatus` or
  `RetentionMode`; bucket policies as JSON. Every document round trips in full and with its required parts only.
- **`k3-auth`, the authentication of K3.** `Credentials` keep their secret and session token as krypt secrets and
  show neither; providers for static credentials, the variables of the environment through knot, chains and a cache
  that refreshes shortly before expiry, shares one refresh among concurrent callers and logs through kore-kheck without
  secrets. AWS Signature Version 4 signs headers, presigns URLs of 1 second to 7 days, signs `aws-chunked` bodies with
  trailing checksums and the policies of browser uploads; Signature Version 4A signs with ECDSA over P-256 for
  Multi-Region Access Points. HMAC, SHA-256 and ECDSA come from krypt; every signature is checked against the examples
  of AWS and the test vector of the AWS common runtime, and secrets shorter than 16 bytes, as RustFS and MinIO use them
  by default, sign as RFC 2104 defines.
- **`k3-client`, the client of K3.** `client { }` validates its whole configuration at once and connects through
  kapi and the HTTP client of the JDK, with TLS through a krypt `TlsContext`, redirects never followed, plain http only
  on request and for loopback addresses unless private networks are allowed too, and answers read within a limit.
  Every attempt is signed anew with Signature Version 4; errors of S3 become `Failure`s, an error inside an answer
  with status 200 as well; a region redirect re-signs once for the region S3 named and the clock is corrected by the
  skew S3 reports. Buckets, objects with put, get, streamed reads verified against their full-object checksum before
  the last byte, head, delete, batch delete, copy, listings and versions, multipart uploads and presigned requests;
  every upload carries a checksum, CRC32C by default, and streamed bodies are sent `aws-chunked` with a trailing
  checksum. Every call runs through kontinuity: idempotent and read-only calls are retried, unsafe ones only when they
  provably never reached S3, a streamed body never. A retry waits as long as a `Retry-After` of S3 asks, cut to
  `maxRetryAfter`, a time limiter can bound a whole call with `callTimeout`, and a circuit breaker, a bulkhead and a
  rate limiter can be added.
  The client logs through kore-kheck without secrets, reports meters and spans to kollect, events to konfetti and its
  health to kollect, drains and closes through the shutdown plan of knot and reads `AWS_REGION` and
  `AWS_ENDPOINT_URL_S3` through the environment of knot.
- **The facets of objects in `k3-client`.** Every bucket offers the tags, the retention and legal holds of S3 Object
  Lock, the access control lists, with canned lists or whole policies, and the storage of its objects: attributes
  without the content, the restoration of archived objects, torrents and S3 Select. The event stream of S3 Select is
  read as it arrives, every message checked against both its CRC32 checksums; an error S3 reports in the stream, a
  damaged message or a stream that ends inside a message ends the call with a failure, and a selection is never
  retried once it reached S3. Objects of directory buckets can be renamed in one atomic step, with conditions on both
  keys and a client token that makes a retry harmless.
- **The settings of buckets in `k3-client`.** Versioning, with MFA delete, lifecycle, Object Lock, replication,
  default encryption, the bucket policy as JSON, its public status, the block of public access, the ownership of
  objects, the access control list, CORS, websites, Transfer Acceleration, who pays for requests, server access logs,
  event notifications, the bucket's tags and its S3 Metadata table, grouped by what they decide; analytics, inventory,
  metrics and Intelligent-Tiering as catalogs by id, listed page by page. Every write carries `Content-MD5`; an invalid
  id is refused before anything is sent.
- **S3 Express One Zone and S3 Object Lambda in `k3-client`.** Directory buckets are listed through the control
  endpoint and their objects are reached through the zonal endpoint of AWS, signed with a session the client creates,
  caches and renews shortly before it expires, presigned URLs included; a session can also be created on request.
  Functions of S3 Object Lambda answer through `objectLambda.respond`, with a CRC32C checksum, to the endpoint the route
  of the event names on AWS.
- **Credentials over HTTP in `k3-client`.** `assumeRole { }` assumes a role through STS with `AssumeRole`, signed by
  any credentials provider, or `AssumeRoleWithWebIdentity`; `instanceCredentials { }` reads the role of an EC2 instance
  through IMDSv2; `containerCredentials { }` reads the credentials ECS and EKS Pod Identity serve, only from `https`
  or the addresses their runtimes use. Every provider is validated at once, reaches only its own destination through
  kapi, reads answers of at most 64 KiB, caches its credentials until shortly before they expire and closes its
  connections on `close`. K3 never reads a file: tokens of web identities and containers that live in files come from
  a `TokenSource` of the application.
- **`ErrorCode.NotFound` in `k3-core`**, the code of an answer with status 404 and no body, as S3 sends it to `HEAD`.
- **`k3-transfer`, parallel and resumable transfers.** `transfer(client, scope) { }` uploads bytes, streams and
  files of katalog in one request or in parts sent in parallel, downloads objects by ranges or by the parts of their
  composite checksum into a sink or a file, copies objects in parts and moves whole directories of katalog under a
  prefix. Every job reports its progress as a `StateFlow` and can be cancelled. A download is pinned to the version and
  entity tag of its first answer, verified part by part and as a whole, and holds back its last chunk until the
  checksum matched; a file is written atomically. A multipart copy keeps the metadata and media type of its source.
  Checkpoints in memory or in files of katalog let a failed upload resume, reusing only parts whose size and checksum
  still match. A failed stream never completes an object, an upload that cannot resume is aborted, keys that would
  leave a target directory are refused, and the transfers drain through the shutdown plan of knot. A bulkhead of
  kontinuity bounds the requests in flight across every transfer by `maxConcurrentParts`, and a retry of kontinuity
  sends or fetches a part again, up to `partAttempts` times, when it arrives corrupted: a checksum that does not match,
  `BadDigest` or a short range.
- **`UploadOptions.mediaType` in `k3-client`**, the `Content-Type` of an object written in parts.
- **`failures` in `k3-transfer`.** An unexpected failure of a background transfer, such as an exception of a sink, is
  logged as an error and handed to the `FailureHandler` of `knot-failure` set in `transfer { }`, with the kind of the
  transfer, such as `s3-upload`, as its origin. Expected failures stay the `Outcome` of the job. A cancellation that
  code of the application throws while the transfer was not cancelled, such as that of an expired `withTimeout`, is
  such a failure too, and `await` rethrows it as the cause of an `IllegalStateException`.
- **A warning for a multipart upload that was not aborted in `k3-transfer`.** Its parts stay in S3 and cost storage; the
  record names the operation, the failure and its status, never the key or a text of S3.

### Changed

- **Built on kreate 5.12.0, kapi and katalog 2.0.1, kollect and kontinuity 3.0.0, konnect 2.1.0, knot 4.0.0,
  krypt 2.0.0 and kxml 1.1.0**, with Ktor 3.6.3, kotlinx-datetime 0.9.0 and Gradle 9.9.4.
- **TLS offers only hybrid post-quantum groups by default**, as krypt 2.0 does. A server or proxy that supports none of
  them is refused with `Failure.Tls`. Migration: enable a hybrid group such as `X25519MLKEM768` on the server, or name
  the classical groups in `namedGroups` of the `TlsContext`, after the hybrid one.

### Fixed

- **The JVM module of `k3-client` exports all its packages**, among them the bucket settings, credentials, presigning
  and multipart uploads, which applications on the module path could not reach before.
- **The groups and signature schemes of the `TlsContext` are enforced.** The HTTP client of the JDK drops both, so a
  connection could use a classical key exchange although the context named only hybrid ones. Every connection of the
  client, and of a credentials provider given a `TlsContext`, now takes its TLS engine from the context.
- **A logger that throws no longer fails a call, a refresh of credentials or a transfer.**
- **Signatures and checkpoints name SHA-256 explicitly**, because the default digest and MAC of krypt 2.0 belong to
  SHA-384, which S3 does not accept in Signature Version 4.

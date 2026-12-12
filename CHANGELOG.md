# Changelog

All notable changes to this project will be documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## Unreleased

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
  provably never reached S3, a streamed body never; a circuit breaker, a bulkhead and a rate limiter can be added.
  The client logs through kore-kheck without secrets, reports meters and spans to kollect, events to konfetti and its
  health to kollect, drains and closes through the shutdown plan of knot and reads `AWS_REGION` and
  `AWS_ENDPOINT_URL_S3` through the environment of knot.
- **`ErrorCode.NotFound` in `k3-core`**, the code of an answer with status 404 and no body, as S3 sends it to `HEAD`.

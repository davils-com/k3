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

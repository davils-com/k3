# Security Policy

## Supported Versions

Security fixes are released for the latest minor version of the current major release.

| Version | Supported |
|---------|-----------|
| 1.0.x   | Yes       |

## Reporting a Vulnerability

**Do not open a public issue for a security problem.**

Report it privately through GitHub's
[private vulnerability reporting](https://github.com/davils-com/k3/security/advisories/new),
or by email to development@davils.com.

Please include:

- the affected K3 version, module, S3 service and JDK,
- a description of the impact — what an attacker gains,
- the steps to reproduce it, ideally as a minimal Kotlin snippet or test,
- any mitigation you are already aware of.

We acknowledge a report within three working days and agree on a disclosure date with you.

## Threat Model

K3 is a library: it runs with the privileges of the application that uses it and talks to the S3 endpoints and the
credentials endpoints the application names. It treats as untrusted everything that does not come from the code of the
application: the network, every answer of S3, every XML and JSON document, every header, the text of errors, event
streams, redirects and the answers of the instance, container and STS endpoints.

K3 guarantees:

- **No plain HTTP by accident.** An `http` endpoint needs an explicit opt-in, and one that is not a loopback address
  needs a second one. TLS comes from the krypt `TlsContext` the application hands in and verifies the name of the
  server.
- **No weaker key exchange than the application chose.** The defaults of krypt offer only hybrid post-quantum groups.
  The HTTP client of the JDK drops the groups and signature schemes it is given and would offer its own, classical
  ones among them; K3 sets those of the `TlsContext` on every TLS engine, so a server that supports none of them is
  refused. Only the application can name classical groups, through `namedGroups` of its context.
- **No request from text.** Every bucket name, object key, query parameter and header value is a typed value,
  validated on construction and percent-encoded into its place, so no input can change the target of a request or
  the request that is signed.
- **Bounded parsing.** Every answer is read within limits for its size, the size of error bodies, events and the
  depth of documents; documents with a document type are refused.
- **Integrity.** Every upload carries a checksum, and a download whose answer carries a full-object checksum is
  verified before its last byte reaches the application.
- **No secret in telemetry.** Secret access keys, session tokens, customer keys and web identity tokens are secrets
  of krypt; log records, events, spans, meters, failures and `toString` carry neither them nor signatures, presigned
  URLs, metadata or bodies, and untrusted text only through `SafeText`.
- **No server text in the records of a transfer.** The log records of `k3-transfer` name the operation, the kind of a
  failure and its status, never a bucket, a key or a text of S3. The record of an unexpected failure and its report to
  the `FailureHandler` carry the exception itself, whose message comes from the code that threw it, such as a sink of
  the application; the logger and the handler decide what they show of it.
- **No repetition of work that left the process.** An unsafe call whose result is unknown is never retried, and a
  streamed body is never sent twice.
- **Credentials only from where they belong.** The instance and container credentials and STS are asked only at the
  hosts their specifications name or the application allows.
- **Files only through katalog.** K3 reads and writes files only through the katalog `FileSystem` the application
  hands to `k3-transfer`.

## Scope

The following are **in scope**:

- a way to make K3 send a request in plain text, trust a server it should not trust or follow a redirect,
- a TLS connection with a group or a signature scheme the `TlsContext` does not name,
- request smuggling or a change of the target of a request through any value K3 accepts,
- a secret, a signature, a presigned URL, metadata or a body in a log record, event, span, meter, failure or
  `toString`,
- a retry that repeats an unsafe call whose result is unknown,
- answers that make K3 use unbounded memory or CPU or crash with an unexpected exception,
- a download whose corruption K3 does not report although S3 sent a checksum.

The following are **not** vulnerabilities in K3:

- a vulnerability in the JDK, an S3 service or a Davils library — report those to the respective project,
- the bucket policies, ACLs and IAM rules of an account,
- `k3-fixture` and `k3-benchmark`, which are never published.

## Verifying a Release

Every release is signed with the Davils release key `36F578E8AD2D4391E0FA6C18154C625FAD370063` and attested by the
pipeline:

```bash
gh attestation verify <jar> --repo davils-com/k3 --signer-repo davils-com/kotlin-workflow
```

Snapshots are not signed.

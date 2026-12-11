# Third-Party Material

No published artifact of K3 contains third-party code.

The S3 API, AWS Signature Version 4 and 4a, the checksum algorithms and the event stream format follow the
specifications named in `standards.lock`. They are specifications, not copied material; the test vectors of AWS and
the check values of the checksum algorithms appear in the tests only.

The build and the tests depend on libraries under their own licenses; `gradle/verification-metadata.xml` records
each of them, and the Trivy license scan of `./gradlew check` checks them. The integration tests start the container
image of RustFS, pinned by digest; it is never part of a published artifact.

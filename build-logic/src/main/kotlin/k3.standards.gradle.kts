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

import java.time.Duration

plugins {
    id("k3.base")
}

kreate {
    assurance {
        standards {
            enabled = true
            reviewEvery = Duration.ofDays(365)

            inventory {
                includes.set(setOf("*.md", "k3-*/src/**"))
            }

            rfc(3986) {
                note = "URI: the endpoints, the virtual-hosted and path-style targets and the percent-encoding of " +
                    "every object key, query parameter and canonical request of k3."
            }
            rfc(9110) {
                note = "HTTP semantics: the methods, status codes, conditional requests, ranges and header fields " +
                    "every S3 call of k3 sends and reads."
            }
            rfc(9112) {
                note = "HTTP/1.1: the chunked framing the aws-chunked uploads of k3 build upon."
            }
            rfc(2104) {
                note = "HMAC: the key derivation and the signatures of AWS Signature Version 4."
            }
            rfc(6234) {
                note = "SHA-256: the payload hashes and the canonical request hash of every signed call."
            }
            rfc(1321) {
                note = "MD5: the Content-MD5 header S3 requires on DeleteObjects and the configuration documents."
            }
            rfc(4648) {
                note = "Base64: the checksum, Content-MD5 and customer key headers of k3."
            }
            rfc(3720) {
                note = "CRC32C (Castagnoli): the default checksum k3 sends and verifies."
            }
            rfc(8259) {
                note = "JSON: the bucket policies, the POST policies and the credentials of the container and " +
                    "instance metadata endpoints."
            }
            rfc(7231) {
                note = "IMF-fixdate: the Last-Modified, Date and If-Modified-Since headers S3 sends and accepts."
            }
            rfc(9846) {
                note = "TLS 1.3: the version every connection of k3 negotiates through krypt-tls."
            }
            github("awslabs/aws-c-auth") {
                note = "AWS Signature Version 4 and 4a: the canonical request, the signing keys, presigned URLs, " +
                    "chunked signing and the test vectors k3 is verified against."
            }
            github("awslabs/aws-checksums") {
                note = "CRC32, CRC32C and CRC64NVME: the checksum algorithms of the x-amz-checksum headers."
            }
            document("aws-sdk-java-v2") {
                note = "The reference behaviour of the S3 operations, the error codes, retries and the event " +
                    "stream format of SelectObjectContent. AWS releases it almost every working day, so it is " +
                    "reviewed at a fixed interval instead of at every release."
                reviewEvery = Duration.ofDays(90)
            }
            unicode {
                note = "Untrusted object keys, metadata, error messages and texts are shown through SafeText of Kore."
            }
        }
    }
}

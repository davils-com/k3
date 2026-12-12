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

@file:OptIn(DavilsInternal::class)

package com.davils.k3.core.endpoint

import com.davils.k3.core.encoding.UriEncoding
import com.davils.k3.core.model.BucketName
import com.davils.k3.core.model.ObjectKey
import com.davils.k3.core.model.Region
import com.davils.konnect.core.port.Port
import com.davils.konnect.internetprotocol.address.IpAddress
import com.davils.kore.core.annotation.DavilsInternal
import com.davils.kore.core.uri.UriReference

private const val AWS_SUFFIX: String = ".amazonaws.com"
private const val LOCALHOST: String = "localhost"
private const val SEPARATOR: String = "/"
private const val PORT_SEPARATOR: Char = ':'
private const val USER_SEPARATOR: Char = '@'
private const val IPV6_OPEN: Char = '['
private const val IPV6_CLOSE: String = "]"
private const val PERCENT: Char = '%'

/**
 * The S3 service a client talks to: AWS in one region, or any service compatible with S3 such as RustFS, MinIO or
 * Ceph. An endpoint never carries credentials, a query or a fragment.
 *
 * @property scheme the scheme.
 * @property host the host in lower case; an IPv6 address keeps its brackets.
 * @property port the port, or `null` for the default port of [scheme].
 * @property basePath the encoded path every request starts with, without a trailing `/`; mostly empty.
 * @since 1.0.0
 */
public class Endpoint private constructor(
    public val scheme: Scheme,
    public val host: String,
    public val port: Port?,
    public val basePath: String,
) {
    /**
     * Whether this endpoint belongs to AWS.
     *
     * @since 1.0.0
     */
    public val isAws: Boolean get() = host.endsWith(AWS_SUFFIX)

    /**
     * Whether requests to this endpoint use TLS.
     *
     * @since 1.0.0
     */
    public val isSecure: Boolean get() = scheme == Scheme.Https

    /**
     * Where a request for [bucket] and [key] goes.
     *
     * A bucket is virtual-hosted only if its name is a valid DNS label without dots, the host is a name and not an
     * address or `localhost`, and [addressing] asks for it; otherwise it is the first segment of the path.
     *
     * @param bucket the bucket, or `null` for a request to the service itself.
     * @param key the key, or `null` for a request to the bucket; without a bucket, a path below the endpoint.
     * @param addressing how the bucket is named.
     * @return the target.
     * @since 1.0.0
     */
    public fun target(
        bucket: BucketName? = null,
        key: ObjectKey? = null,
        addressing: Addressing = Addressing.Auto,
    ): Target {
        val keyPath = key?.let { present -> SEPARATOR + UriEncoding.path(present.value) }.orEmpty()
        val servicePath = basePath + keyPath.ifEmpty { SEPARATOR }
        val named = bucket ?: return Target(scheme = scheme, host = host, port = port, path = servicePath)
        val isVirtual = isVirtual(named, addressing)
        val targetHost = "${named.value}.$host".takeIf { isVirtual } ?: host
        val bucketPath = "".takeIf { isVirtual } ?: SEPARATOR + UriEncoding.component(named.value)
        val path = (bucketPath + keyPath).ifEmpty { SEPARATOR }
        return Target(scheme = scheme, host = targetHost, port = port, path = basePath + path)
    }

    override fun equals(other: Any?): Boolean = other is Endpoint && other.toString() == toString()

    override fun hashCode(): Int = toString().hashCode()

    override fun toString(): String = Target(scheme = scheme, host = host, port = port, path = basePath).url()

    private fun isVirtual(bucket: BucketName, addressing: Addressing): Boolean {
        val isNamedHost = !host.startsWith(IPV6_OPEN) && IpAddress.parseOrNull(host) == null && host != LOCALHOST
        val isPossible = bucket.isVirtualHostable && isNamedHost
        val isAutomatic = addressing == Addressing.Auto && isAws
        return isPossible && (addressing == Addressing.VirtualHosted || isAutomatic)
    }

    /**
     * Making of endpoints.
     *
     * @since 1.0.0
     */
    public companion object {
        /**
         * Reads [url] as an endpoint.
         *
         * @param url the URL, such as `https://s3.eu-central-1.amazonaws.com` or `http://localhost:9000`.
         * @return the endpoint, or `null` if [url] is no absolute http or https URL with a host, or carries user
         *   information, a query or a fragment.
         * @since 1.0.0
         */
        public fun parseOrNull(url: String): Endpoint? {
            val reference = UriReference.parseOrNull(url)?.takeIf(::isPlain) ?: return null
            val scheme = Scheme.entries.firstOrNull { entry -> entry.value == reference.scheme?.lowercase() }
            return scheme?.let { present -> endpointOf(scheme = present, reference = reference) }
        }

        private fun isPlain(reference: UriReference): Boolean = reference.query == null && reference.fragment == null

        private fun endpointOf(scheme: Scheme, reference: UriReference): Endpoint? {
            val (host, port) = splitAuthority(reference.authority) ?: return null
            val explicit = port.takeIf { present -> present != scheme.defaultPort }
            val basePath = reference.path.removeSuffix(SEPARATOR)
            return Endpoint(scheme = scheme, host = host.lowercase(), port = explicit, basePath = basePath)
        }

        /**
         * Reads [url] as an endpoint, as [parseOrNull] does.
         *
         * @param url the URL.
         * @return the endpoint.
         * @throws IllegalArgumentException if [url] is no endpoint; the message never repeats it.
         * @since 1.0.0
         */
        public fun parse(url: String): Endpoint = requireNotNull(parseOrNull(url)) {
            "An endpoint is an http or https URL with a host and without user, query or fragment"
        }

        /**
         * The endpoint of S3 on AWS in [region].
         *
         * @param region the region.
         * @param isDualStack whether the endpoint answers over IPv4 and IPv6.
         * @param isFips whether the endpoint uses cryptography validated under FIPS 140.
         * @param isAccelerated whether the endpoint uses transfer acceleration.
         * @return the endpoint.
         * @throws IllegalArgumentException if both [isFips] and [isAccelerated] are set, which AWS does not offer.
         * @since 1.0.0
         */
        public fun aws(
            region: Region,
            isDualStack: Boolean = false,
            isFips: Boolean = false,
            isAccelerated: Boolean = false,
        ): Endpoint {
            require(!(isAccelerated && isFips)) { "Transfer acceleration has no FIPS endpoint" }
            val service = "s3-fips".takeIf { isFips } ?: "s3-accelerate".takeIf { isAccelerated } ?: "s3"
            val stack = ".dualstack".takeIf { isDualStack }.orEmpty()
            val location = "".takeIf { isAccelerated } ?: ".${region.value}"
            return Endpoint(
                scheme = Scheme.Https,
                host = "$service$stack$location$AWS_SUFFIX",
                port = null,
                basePath = "",
            )
        }

        private fun splitAuthority(text: String?): Pair<String, Port?>? {
            val authority = text?.takeIf { present -> USER_SEPARATOR !in present } ?: return null
            val isLiteral = authority.startsWith(IPV6_OPEN)
            val hostEnd = (authority.indexOf(IPV6_CLOSE) + 1).takeIf { isLiteral } ?: authority.indexOf(PORT_SEPARATOR)
            val host = authority.takeIf { hostEnd <= 0 } ?: authority.substring(startIndex = 0, endIndex = hostEnd)
            val portText = authority.removePrefix(host)
            val port = portText.removePrefix(PORT_SEPARATOR.toString()).takeIf { portText.isNotEmpty() }
            val parsed = port?.let(Port::parseOrNull)
            val isValid = host.isNotEmpty() && (port == null || parsed != null) && isHost(host, isLiteral)
            return (host to parsed).takeIf { isValid }
        }

        private fun isHost(host: String, isLiteral: Boolean): Boolean {
            val literal = host.removePrefix(IPV6_OPEN.toString()).removeSuffix(IPV6_CLOSE)
            val isAddress = IpAddress.parseOrNull(literal) != null
            return isAddress.takeIf { isLiteral } ?: (PERCENT !in host)
        }
    }
}

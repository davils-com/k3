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

package com.davils.k3.client

import com.davils.k3.auth.credentials.cachedCredentials
import com.davils.k3.auth.credentials.environmentCredentials
import com.davils.k3.core.endpoint.Endpoint
import com.davils.k3.core.model.Region
import com.davils.knot.environment.Environment

private const val REGION: String = "AWS_REGION"
private const val DEFAULT_REGION: String = "AWS_DEFAULT_REGION"
private const val S3_ENDPOINT: String = "AWS_ENDPOINT_URL_S3"
private const val ENDPOINT: String = "AWS_ENDPOINT_URL"

/**
 * Takes the region, the endpoint and the credentials of the client from the `AWS_*` variables of [environment]:
 * `AWS_REGION` or else `AWS_DEFAULT_REGION`, `AWS_ENDPOINT_URL_S3` or else `AWS_ENDPOINT_URL`, and, unless credentials
 * were set, `AWS_ACCESS_KEY_ID`, `AWS_SECRET_ACCESS_KEY` and `AWS_SESSION_TOKEN`, cached. A variable that is not set
 * keeps what the builder holds; one that is set to a value of the wrong form is left out as well, so that validation
 * still names what is missing.
 *
 * @receiver the builder.
 * @param environment the environment, by default the one of the process.
 * @since 1.0.0
 */
public fun ClientBuilder.environment(environment: Environment = Environment.SYSTEM) {
    val regionText = environment.variable(REGION) ?: environment.variable(DEFAULT_REGION)
    val endpointText = environment.variable(S3_ENDPOINT) ?: environment.variable(ENDPOINT)
    val parsedRegion = regionText?.let { text -> Region.parseOrNull(text.trim()) }
    val parsedEndpoint = endpointText?.let { text -> Endpoint.parseOrNull(text.trim()) }
    parsedRegion?.let { found -> region = found }
    parsedEndpoint?.let { found -> endpoint = found }
    if (credentials == null) credentials = cachedCredentials(environmentCredentials(environment), logger = logger)
}

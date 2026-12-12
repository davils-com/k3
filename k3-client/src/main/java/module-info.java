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

@SuppressWarnings({"module", "requires-automatic", "requires-transitive-automatic"})
module com.davils.k3.client {
    requires transitive kotlin.stdlib;
    requires transitive com.davils.k3.core;
    requires transitive com.davils.k3.auth;
    requires transitive com.davils.kapi.runtime.core;
    requires transitive com.davils.kapi.runtime.client;
    requires transitive com.davils.kontinuity.core;
    requires transitive com.davils.kontinuity.retry;
    requires transitive com.davils.kontinuity.circuitbreaker;
    requires transitive com.davils.kontinuity.bulkhead;
    requires transitive com.davils.kontinuity.ratelimiter;
    requires transitive com.davils.kontinuity.policy;
    requires transitive com.davils.knot.shutdown;
    requires transitive com.davils.knot.environment;
    requires transitive com.davils.kore.kheck;
    requires transitive com.davils.kollect.core;
    requires transitive com.davils.konfetti.core;
    requires transitive com.davils.krypt.tls;
    requires transitive kotlinx.coroutines.core;
    requires transitive kotlinx.datetime;
    requires com.davils.konnect.internetprotocol;
    requires io.ktor.client.core;
    requires io.ktor.client.java;
    requires java.net.http;
    requires kotlinx.serialization.json;

    exports com.davils.k3.client;
    exports com.davils.k3.client.bucket;
    exports com.davils.k3.client.credentials;
    exports com.davils.k3.client.lambda;
    exports com.davils.k3.client.objects;
    exports com.davils.k3.client.presign;
    exports com.davils.k3.client.settings;
    exports com.davils.k3.client.uploads;
}

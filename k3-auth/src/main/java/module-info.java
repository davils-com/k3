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
module com.davils.k3.auth {
    requires transitive kotlin.stdlib;
    requires transitive com.davils.k3.core;
    requires transitive com.davils.kore.kheck;
    requires transitive com.davils.knot.environment;
    requires transitive com.davils.krypt.primitive;
    requires transitive kotlinx.coroutines.core;
    requires kotlinx.serialization.json;

    exports com.davils.k3.auth.credentials;
    exports com.davils.k3.auth.post;
    exports com.davils.k3.auth.request;
    exports com.davils.k3.auth.signing;
}

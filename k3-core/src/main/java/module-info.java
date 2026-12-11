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

/**
 * The foundation of K3: the S3 model, failures and error codes, checksums and the percent-encoding of AWS Signature
 * Version 4.
 */
@SuppressWarnings({"module", "requires-automatic", "requires-transitive-automatic"})
module com.davils.k3.core {
    requires transitive kotlin.stdlib;
    requires transitive kotlinx.io.bytestring;
    requires transitive com.davils.kore.core;
    requires transitive com.davils.krypt.core;
    requires transitive com.davils.konnect.core;
    requires transitive com.davils.kxml.serialization;
    requires transitive kotlinx.serialization.core;
    requires com.davils.krypt.primitive;
    requires com.davils.konnect.internetprotocol;
    requires kotlinx.serialization.json;

    exports com.davils.k3.core;
    exports com.davils.k3.core.checksum;
    exports com.davils.k3.core.contract.accelerate;
    exports com.davils.k3.core.contract.access;
    exports com.davils.k3.core.contract.analytics;
    exports com.davils.k3.core.contract.attributes;
    exports com.davils.k3.core.contract.bucket;
    exports com.davils.k3.core.contract.common;
    exports com.davils.k3.core.contract.cors;
    exports com.davils.k3.core.contract.delete;
    exports com.davils.k3.core.contract.encryption;
    exports com.davils.k3.core.contract.error;
    exports com.davils.k3.core.contract.inventory;
    exports com.davils.k3.core.contract.lifecycle;
    exports com.davils.k3.core.contract.listing;
    exports com.davils.k3.core.contract.lock;
    exports com.davils.k3.core.contract.logging;
    exports com.davils.k3.core.contract.metadata;
    exports com.davils.k3.core.contract.metrics;
    exports com.davils.k3.core.contract.multipart;
    exports com.davils.k3.core.contract.notification;
    exports com.davils.k3.core.contract.payment;
    exports com.davils.k3.core.contract.policy;
    exports com.davils.k3.core.contract.replication;
    exports com.davils.k3.core.contract.restore;
    exports com.davils.k3.core.contract.select;
    exports com.davils.k3.core.contract.session;
    exports com.davils.k3.core.contract.tagging;
    exports com.davils.k3.core.contract.tiering;
    exports com.davils.k3.core.contract.versioning;
    exports com.davils.k3.core.contract.website;
    exports com.davils.k3.core.encoding;
    exports com.davils.k3.core.encryption;
    exports com.davils.k3.core.endpoint;
    exports com.davils.k3.core.failure;
    exports com.davils.k3.core.model;
    exports com.davils.k3.core.xml;
}

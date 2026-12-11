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

package com.davils.k3.core.model

import com.davils.k3.core.Limits
import com.davils.k3.core.contract.internal.InstantSerializer
import com.davils.k3.core.model.internal.PartNumberSerializer
import com.davils.k3.core.model.internal.StorageClassSerializer
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

private val kinds: Map<String, ValueKind<*>> = mapOf(
    "AccessTier" to ValueKind(
        parseOrNull = AccessTier::parseOrNull,
        parse = AccessTier::parse,
        serializer = AccessTier.serializer(),
        constants = listOf(AccessTier.ArchiveAccess, AccessTier.DeepArchiveAccess),
    ),
    "AccountId" to ValueKind(
        parseOrNull = AccountId::parseOrNull,
        parse = AccountId::parse,
        serializer = AccountId.serializer(),
        constants = emptyList(),
    ),
    "EncryptionAlgorithm" to ValueKind(
        parseOrNull = EncryptionAlgorithm::parseOrNull,
        parse = EncryptionAlgorithm::parse,
        serializer = EncryptionAlgorithm.serializer(),
        constants = listOf(EncryptionAlgorithm.Aes256, EncryptionAlgorithm.Kms, EncryptionAlgorithm.DualLayerKms),
    ),
    "NotificationEvent" to ValueKind(
        parseOrNull = NotificationEvent::parseOrNull,
        parse = NotificationEvent::parse,
        serializer = NotificationEvent.serializer(),
        constants = listOf(
            NotificationEvent.ObjectCreated,
            NotificationEvent.ObjectRemoved,
            NotificationEvent.ObjectRestore,
            NotificationEvent.Replication,
            NotificationEvent.LifecycleExpiration,
        ),
    ),
    "Frequency" to ValueKind(
        parseOrNull = Frequency::parseOrNull,
        parse = Frequency::parse,
        serializer = Frequency.serializer(),
        constants = listOf(Frequency.Daily, Frequency.Weekly),
    ),
    "InventoryFormat" to ValueKind(
        parseOrNull = InventoryFormat::parseOrNull,
        parse = InventoryFormat::parse,
        serializer = InventoryFormat.serializer(),
        constants = listOf(InventoryFormat.Csv, InventoryFormat.Orc, InventoryFormat.Parquet),
    ),
    "LegalHoldStatus" to ValueKind(
        parseOrNull = LegalHoldStatus::parseOrNull,
        parse = LegalHoldStatus::parse,
        serializer = LegalHoldStatus.serializer(),
        constants = listOf(LegalHoldStatus.On, LegalHoldStatus.Off),
    ),
    "MetadataTableStatus" to ValueKind(
        parseOrNull = MetadataTableStatus::parseOrNull,
        parse = MetadataTableStatus::parse,
        serializer = MetadataTableStatus.serializer(),
        constants = listOf(MetadataTableStatus.Creating, MetadataTableStatus.Active, MetadataTableStatus.Failed),
    ),
    "ObjectOwnership" to ValueKind(
        parseOrNull = ObjectOwnership::parseOrNull,
        parse = ObjectOwnership::parse,
        serializer = ObjectOwnership.serializer(),
        constants = listOf(
            ObjectOwnership.BucketOwnerPreferred,
            ObjectOwnership.ObjectWriter,
            ObjectOwnership.BucketOwnerEnforced,
        ),
    ),
    "Payer" to ValueKind(
        parseOrNull = Payer::parseOrNull,
        parse = Payer::parse,
        serializer = Payer.serializer(),
        constants = listOf(Payer.Requester, Payer.BucketOwner),
    ),
    "Permission" to ValueKind(
        parseOrNull = Permission::parseOrNull,
        parse = Permission::parse,
        serializer = Permission.serializer(),
        constants = listOf(
            Permission.FullControl,
            Permission.Write,
            Permission.WriteAcp,
            Permission.Read,
            Permission.ReadAcp,
        ),
    ),
    "RetentionMode" to ValueKind(
        parseOrNull = RetentionMode::parseOrNull,
        parse = RetentionMode::parse,
        serializer = RetentionMode.serializer(),
        constants = listOf(RetentionMode.Governance, RetentionMode.Compliance),
    ),
    "RuleStatus" to ValueKind(
        parseOrNull = RuleStatus::parseOrNull,
        parse = RuleStatus::parse,
        serializer = RuleStatus.serializer(),
        constants = listOf(RuleStatus.Enabled, RuleStatus.Disabled),
    ),
    "RetrievalTier" to ValueKind(
        parseOrNull = RetrievalTier::parseOrNull,
        parse = RetrievalTier::parse,
        serializer = RetrievalTier.serializer(),
        constants = listOf(RetrievalTier.Standard, RetrievalTier.Bulk, RetrievalTier.Expedited),
    ),
    "VersioningStatus" to ValueKind(
        parseOrNull = VersioningStatus::parseOrNull,
        parse = VersioningStatus::parse,
        serializer = VersioningStatus.serializer(),
        constants = listOf(VersioningStatus.Enabled, VersioningStatus.Suspended),
    ),
)

class ValueTest : FunSpec({
    kinds.forEach { (name, kind) ->
        test("$name is read, shown and serialized") {
            kind.check()
        }
    }

    test("the values of the core read and refuse their wire form") {
        Json.decodeFromString(StorageClassSerializer, "\"STANDARD\"") shouldBe StorageClass.Standard
        shouldThrow<SerializationException> { Json.decodeFromString(StorageClassSerializer, QUOTED_BLANK) }
        Json.decodeFromString(PartNumberSerializer, "1") shouldBe PartNumber.First
        Json.encodeToString(PartNumberSerializer, PartNumber.Last) shouldBe "${Limits.LAST_PART_NUMBER}"
        shouldThrow<SerializationException> { Json.decodeFromString(PartNumberSerializer, "0") }
        shouldThrow<SerializationException> { Json.decodeFromString(InstantSerializer, "\"yesterday\"") }
    }
})

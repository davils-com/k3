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

package com.davils.k3.transfer

import com.davils.k3.client.objects.ListEntry
import com.davils.k3.core.failure.Failure
import com.davils.k3.transfer.fixture.FakeStore
import com.davils.k3.transfer.fixture.MIB
import com.davils.k3.transfer.fixture.TINY
import com.davils.k3.transfer.fixture.TWO_PARTS
import com.davils.k3.transfer.fixture.bucket
import com.davils.k3.transfer.fixture.bytesOf
import com.davils.k3.transfer.fixture.fails
import com.davils.k3.transfer.fixture.memory
import com.davils.k3.transfer.fixture.parted
import com.davils.k3.transfer.fixture.success
import com.davils.k3.transfer.fixture.transferOf
import com.davils.k3.transfer.fixture.usingFiles
import com.davils.katalog.core.file.FileResult
import com.davils.kore.core.outcome.Outcome
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import kotlinx.coroutines.flow.flowOf

private const val RESTORE: String = "restore"
private const val PHOTOS: String = "photos"
private const val PREFIX: String = "photos/"
private const val FILES: Int = 3
private const val TOO_LONG: Int = 2_000

class DirectoryTest : FunSpec({
    context("upload") {
        test("upload every file below a directory under a prefix, small ones at once and large ones in parts") {
            usingFiles { files ->
                files.write(memory("tree/a.txt"), flowOf(bytesOf(TINY)))
                files.write(memory("tree/sub/b.txt"), flowOf(bytesOf(TINY + 1)))
                files.write(memory("tree/sub/large.bin"), flowOf(bytesOf(TWO_PARTS)))
                val store = FakeStore()
                val transfer = transferOf(store, this) { parted() }

                val job = transfer.uploadDirectory(TransferDirectory(files, memory("tree")), bucket, "backup/")

                job.await().success() shouldBe DirectoryTransfer(files = 3, bytes = 6L * MIB + 7)
                store.objects.keys shouldBe setOf("backup/a.txt", "backup/sub/b.txt", "backup/sub/large.bin")
                job.progress.value.completedParts shouldBe FILES
            }
        }

        test("refuse a directory with too many files, a missing directory and names that are no keys") {
            usingFiles { files ->
                files.write(memory("tree/a.txt"), flowOf(bytesOf(TINY)))
                files.write(memory("tree/b.txt"), flowOf(bytesOf(TINY)))
                val directory = TransferDirectory(files, memory("tree"))
                val limited = transferOf(FakeStore(), this) { maxDirectoryFiles = 1 }
                val transfer = transferOf(FakeStore(), this)

                limited.uploadDirectory(directory, bucket).fails<Failure.Refused>()
                transfer
                    .uploadDirectory(TransferDirectory(files, memory("none")), bucket)
                    .fails<Failure.Storage>()
                transfer.uploadDirectory(directory, bucket, "x".repeat(TOO_LONG)).fails<Failure.Refused>()
            }
        }
    }

    context("download") {
        test("download every object under a prefix to the files its keys name, skipping folders") {
            usingFiles { files ->
                val store = FakeStore()
                store.store("photos/a.bin", bytesOf(TINY))
                store.store("photos/sub/b.bin", bytesOf(TWO_PARTS))
                store.store("photos/folder/", bytesOf(0))
                store.store("other/c.bin", bytesOf(2))
                store.extraEntries += Outcome.Success(ListEntry.Prefix("photos/deeper/"))
                val transfer = transferOf(store, this) { parted() }

                val job = transfer.downloadDirectory(bucket, PREFIX, TransferDirectory(files, memory(RESTORE)))

                job.await().success() shouldBe DirectoryTransfer(files = 2, bytes = 6L * MIB + 3)
                files.stat(memory("restore/a.bin")).shouldBeInstanceOf<FileResult.Success<*>>()
                files.stat(memory("restore/sub/b.bin")).shouldBeInstanceOf<FileResult.Success<*>>()
                files.stat(memory("restore/c.bin")).shouldBeInstanceOf<FileResult.Failure>()
            }
        }

        test("refuse a key that would write outside the target before anything is written") {
            usingFiles { files ->
                val store = FakeStore()
                store.store("photos/a.bin", bytesOf(TINY))
                store.store("photos/../escape.bin", bytesOf(TINY))
                val target = TransferDirectory(files, memory(RESTORE))

                val transfer = transferOf(store, this)

                transfer.downloadDirectory(bucket, PREFIX, target).fails<Failure.Refused>()

                store.reads.size shouldBe 0
                files.stat(memory("restore/a.bin")).shouldBeInstanceOf<FileResult.Failure>()
            }
        }

        test("refuse a key that names the target itself, too many objects and a failed listing") {
            usingFiles { files ->
                val store = FakeStore()
                store.store(PHOTOS, bytesOf(TINY))
                val target = TransferDirectory(files, memory(RESTORE))
                val transfer = transferOf(store, this)

                transfer.downloadDirectory(bucket, PHOTOS, target).fails<Failure.Refused>()
                store.store("photos/a", bytesOf(1))
                val limited = transferOf(store, this) { maxDirectoryFiles = 1 }
                limited.downloadDirectory(bucket, PHOTOS, target).fails<Failure.Refused>()
                store.failures["list"] = Failure.Refused("down")
                transfer.downloadDirectory(bucket, "none/", target).fails<Failure.Refused>()
            }
        }
    }
})

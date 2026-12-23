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

package com.davils.k3.transfer.checkpoint

import com.davils.k3.core.model.BucketName
import com.davils.k3.core.model.ObjectKey
import com.davils.k3.core.model.UploadId
import com.davils.k3.transfer.fixture.bucket
import com.davils.k3.transfer.fixture.key
import com.davils.k3.transfer.fixture.memory
import com.davils.k3.transfer.fixture.usingFiles
import com.davils.katalog.core.FileEntry
import com.davils.katalog.core.FileSystem
import com.davils.katalog.core.file.FileResult
import com.davils.katalog.core.path.Path
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import io.kotest.matchers.string.shouldNotContain
import io.kotest.matchers.types.shouldBeInstanceOf
import kotlinx.coroutines.flow.flowOf
import kotlinx.io.bytestring.encodeToByteString

private const val STATE: String = "state"
private const val SHA256_OF_NAME: String = "ebb05127b3aedbda7b61ce821058bc2d4bfbe53799d8fba358e13754464de187"

private val checkpoint: Checkpoint =
    Checkpoint(bucket = bucket, key = key, uploadId = UploadId.parse("u-1"), size = 10, partSize = 5)

private suspend fun FileSystem.single(directory: Path): Path {
    val listed = list(directory).shouldBeInstanceOf<FileResult.Success<List<FileEntry>>>()
    return listed.value.single().path
}

class CheckpointStoresTest : FunSpec({
    context("memory") {
        test("save, load and remove a checkpoint") {
            val store = memoryCheckpoints()

            store.save(checkpoint) shouldBe true
            store.load(bucket, key) shouldBe checkpoint
            store.remove(bucket, key) shouldBe true
            store.load(bucket, key).shouldBeNull()
            store.toString() shouldBe "CheckpointStore(memory, size=0)"
        }
    }

    context("files") {
        test("save a checkpoint as a file named after its bucket and key, load and remove it") {
            usingFiles { files ->
                val store = fileCheckpoints(files, memory(STATE))

                store.save(checkpoint) shouldBe true
                store.load(bucket, key) shouldBe checkpoint
                val name = files.single(memory(STATE)).name.orEmpty()
                name shouldNotContain key.value
                name shouldBe SHA256_OF_NAME + ".json"
                store.load(BucketName.parse("other"), key).shouldBeNull()
                store.remove(bucket, key) shouldBe true
                store.remove(bucket, key) shouldBe true
                store.load(bucket, key).shouldBeNull()
                store.toString() shouldBe "CheckpointStore(file)"
            }
        }

        test("treat a file that is too large, malformed, incomplete or for another key as no checkpoint") {
            usingFiles { files ->
                val store = fileCheckpoints(files, memory(STATE))
                store.save(checkpoint)
                val path = files.single(memory(STATE))
                val documents = listOf(
                    "x".repeat(70_000),
                    "not json",
                    "[]",
                    """{"bucket":"photos","key":"big.bin","uploadId":"u-1","size":"10","partSize":5}""",
                    """{"bucket":"photos","key":"big.bin","uploadId":"u-1","size":-1,"partSize":5}""",
                    """{"bucket":"photos","key":"big.bin","uploadId":"u-1","size":10,"partSize":0}""",
                    """{"bucket":"photos","key":"other","uploadId":"u-1","size":10,"partSize":5}""",
                    """{"bucket":1,"key":"big.bin","uploadId":"u-1","size":10,"partSize":5}""",
                    """{"bucket":"other","key":"big.bin","uploadId":"u-1","size":10,"partSize":5}""",
                    """{"bucket":"Bad Bucket","key":"big.bin","uploadId":"u-1","size":10,"partSize":5}""",
                    """{"key":"big.bin","uploadId":"u-1","size":10,"partSize":5}""",
                    """{"bucket":"photos","uploadId":"u-1","size":10,"partSize":5}""",
                    """{"bucket":"photos","key":"","uploadId":"u-1","size":10,"partSize":5}""",
                    """{"bucket":"photos","key":"big.bin","size":10,"partSize":5}""",
                    """{"bucket":"photos","key":"big.bin","uploadId":" ","size":10,"partSize":5}""",
                    """{"bucket":"photos","key":"big.bin","uploadId":"u-1","partSize":5}""",
                    """{"bucket":"photos","key":"big.bin","uploadId":"u-1","size":10}""",
                    """{"bucket":"photos","key":"big.bin","uploadId":"u-1","size":10,"partSize":"5"}""",
                    """{"bucket":[],"key":"big.bin","uploadId":"u-1","size":10,"partSize":5}""",
                    """{"bucket":"photos","key":"big.bin","uploadId":"u-1","size":1.5,"partSize":5}""",
                )
                documents.forEach { document ->
                    files.write(path, flowOf(document.encodeToByteString()))
                    store.load(bucket, key).shouldBeNull()
                }
            }
        }

        test("report a checkpoint it cannot save") {
            usingFiles { files ->
                val store = fileCheckpoints(files, Path.parse("other://state"))

                store.save(checkpoint) shouldBe false
                store.remove(bucket, key) shouldBe true
            }
        }
    }

    context("values") {
        test("compare by value, describe without the key and refuse impossible sizes") {
            val same = Checkpoint(bucket = bucket, key = key, uploadId = UploadId.parse("u-1"), size = 10, partSize = 5)

            same shouldBe checkpoint
            checkpoint shouldNotBe Any()
            same.hashCode() shouldBe checkpoint.hashCode()
            checkpoint.toString() shouldBe "Checkpoint(bucket=photos, size=10, partSize=5)"
            listOf(checkpoint, same).toSet() shouldHaveSize 1
            shouldThrow<IllegalArgumentException> {
                Checkpoint(
                    bucket = bucket,
                    key = ObjectKey.parse("a"),
                    uploadId = UploadId.parse("u"),
                    size = -1,
                    partSize = 5,
                )
            }
            shouldThrow<IllegalArgumentException> {
                Checkpoint(
                    bucket = bucket,
                    key = ObjectKey.parse("a"),
                    uploadId = UploadId.parse("u"),
                    size = 1,
                    partSize = 0,
                )
            }
        }
    }
})

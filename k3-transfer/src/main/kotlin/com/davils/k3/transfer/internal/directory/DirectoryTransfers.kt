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

package com.davils.k3.transfer.internal.directory

import com.davils.k3.client.objects.ListEntry
import com.davils.k3.core.contract.listing.ObjectSummary
import com.davils.k3.core.failure.Failure
import com.davils.k3.core.model.BucketName
import com.davils.k3.core.model.ObjectKey
import com.davils.k3.transfer.DirectoryTransfer
import com.davils.k3.transfer.TransferConfiguration
import com.davils.k3.transfer.TransferDirectory
import com.davils.k3.transfer.TransferSource
import com.davils.k3.transfer.TransferTarget
import com.davils.k3.transfer.internal.download.DownloadSource
import com.davils.k3.transfer.internal.download.Downloads
import com.davils.k3.transfer.internal.engine.Fault
import com.davils.k3.transfer.internal.engine.Parallel
import com.davils.k3.transfer.internal.engine.ProgressTracker
import com.davils.k3.transfer.internal.engine.orFault
import com.davils.k3.transfer.internal.store.TransferStore
import com.davils.k3.transfer.internal.store.UploadTarget
import com.davils.k3.transfer.internal.upload.Uploads
import com.davils.katalog.core.file.FileResult
import com.davils.katalog.core.path.Path

private const val SEPARATOR: String = "/"
private const val TOO_MANY: String = "the directory holds more files than a transfer may"
private const val UNLISTABLE: String = "the file system cannot list the directory"
private const val INVALID_KEY: String = "a file has a name that is no object key"
private const val OUTSIDE: String = "an object key names no path below the target directory"

internal class DirectoryTransfers(
    private val store: TransferStore,
    private val uploads: Uploads,
    private val downloads: Downloads,
    private val configuration: TransferConfiguration,
) {
    suspend fun upload(
        source: TransferDirectory,
        bucket: BucketName,
        prefix: String,
        tracker: ProgressTracker,
    ): DirectoryTransfer {
        val files = filesOf(source)
        tracker.planned(files.sumOf { file -> file.size }, files.size)
        val targets = files.map { file ->
            val key = keyOf(prefix = prefix, root = source.path, file = file.path)
            file to UploadTarget(bucket, key)
        }
        val sizes = inTurn(targets, size = { (file, _) -> file.size }) { (file, target) ->
            val inner = ProgressTracker()
            uploads.upload(target, TransferSource.File(source.fileSystem, file.path), inner)
            val bytes = inner.progress.value.transferredBytes
            tracker.advanced(bytes)
            bytes
        }
        return DirectoryTransfer(files = files.size, bytes = sizes.sum())
    }

    suspend fun download(
        bucket: BucketName,
        prefix: String,
        target: TransferDirectory,
        tracker: ProgressTracker,
    ): DirectoryTransfer {
        val objects = objectsOf(bucket, prefix)
        val files = objects.map { summary -> summary to pathOf(target, prefix, summary.key) }
        val bytes = objects.sumOf { summary -> summary.size }
        tracker.planned(bytes, files.size)
        inTurn(files, size = { (summary, _) -> summary.size }) { (summary, path) ->
            val source = DownloadSource(bucket, summary.key)
            downloads.download(source, TransferTarget.File(target.fileSystem, path), ProgressTracker())
            tracker.advanced(summary.size)
        }
        return DirectoryTransfer(files = files.size, bytes = bytes)
    }

    private suspend fun <T, R> inTurn(items: List<T>, size: (T) -> Long, work: suspend (T) -> R): List<R> {
        val (small, large) = items.partition { item -> size(item) <= configuration.multipartThreshold }
        val parallel = Parallel.all(count = small.size, concurrency = configuration.concurrency) { index ->
            work(small[index])
        }
        val sequential = large.map { item -> work(item) }
        return parallel + sequential
    }

    private suspend fun filesOf(directory: TransferDirectory): List<LocalFile> {
        val found = mutableListOf<LocalFile>()
        directory.fileSystem.walk(directory.path).collect { result ->
            val entry = (result as? FileResult.Success)?.value ?: throw Fault(Failure.Storage(UNLISTABLE))
            if (entry.isFile) found += LocalFile(entry.path, entry.attributes.size)
            if (found.size > configuration.maxDirectoryFiles) throw Fault(Failure.Refused(TOO_MANY))
        }
        return found
    }

    private fun keyOf(prefix: String, root: Path, file: Path): ObjectKey {
        val relative = file.segments.drop(root.segments.size)
        val key = ObjectKey.parseOrNull(prefix + relative.joinToString(SEPARATOR))
        return key ?: throw Fault(Failure.Refused(INVALID_KEY))
    }

    private suspend fun objectsOf(bucket: BucketName, prefix: String): List<ObjectSummary> {
        val found = mutableListOf<ObjectSummary>()
        store.list(bucket, prefix).collect { outcome ->
            val summary = (outcome.orFault() as? ListEntry.Object)?.summary
            if (summary != null && !summary.key.value.endsWith(SEPARATOR)) found += summary
            if (found.size > configuration.maxDirectoryFiles) throw Fault(Failure.Refused(TOO_MANY))
        }
        return found
    }

    private fun pathOf(target: TransferDirectory, prefix: String, key: ObjectKey): Path {
        val relative = key.value.removePrefix(prefix).trimStart('/')
        val path = target.path.resolveOrNull(relative)
        val below = path?.takeIf { found -> found != target.path && found.startsWith(target.path) }
        return below ?: throw Fault(Failure.Refused(OUTSIDE))
    }
}

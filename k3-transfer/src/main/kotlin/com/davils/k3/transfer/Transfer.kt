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

import com.davils.k3.client.objects.CopySource
import com.davils.k3.client.objects.ObjectHead
import com.davils.k3.client.objects.PutResult
import com.davils.k3.client.uploads.UploadOptions
import com.davils.k3.core.encryption.Encryption
import com.davils.k3.core.failure.Failure
import com.davils.k3.core.model.BucketName
import com.davils.k3.core.model.ObjectKey
import com.davils.k3.core.model.VersionId
import com.davils.k3.transfer.internal.copy.Copies
import com.davils.k3.transfer.internal.directory.DirectoryTransfers
import com.davils.k3.transfer.internal.download.DownloadSource
import com.davils.k3.transfer.internal.download.Downloads
import com.davils.k3.transfer.internal.engine.Activity
import com.davils.k3.transfer.internal.engine.Job
import com.davils.k3.transfer.internal.engine.PartGuard
import com.davils.k3.transfer.internal.engine.ProgressTracker
import com.davils.k3.transfer.internal.engine.Reporter
import com.davils.k3.transfer.internal.engine.TransferLog
import com.davils.k3.transfer.internal.store.TransferStore
import com.davils.k3.transfer.internal.store.UploadTarget
import com.davils.k3.transfer.internal.upload.Uploads
import com.davils.kore.core.failure.attempted
import com.davils.kore.core.outcome.Outcome
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.async
import kotlin.time.Duration
import kotlin.time.TimeSource

private const val DRAINING: String = "draining"

/**
 * Moves objects, files and directories between S3 and katalog in parallel parts, with progress and checkpoints.
 *
 * Every transfer runs as a coroutine of the scope the transfer was created with and is safe to start from any
 * coroutine. Uploads carry a checksum of every part, downloads verify every full-object checksum before the last
 * byte reaches the target, and a download reads every part of the one version and entity tag its head named.
 *
 * @since 1.0.0
 */
public class Transfer internal constructor(
    store: TransferStore,
    private val scope: CoroutineScope,
    /**
     * How this transfer works.
     *
     * @since 1.0.0
     */
    public val configuration: TransferConfiguration,
    guard: PartGuard,
    name: String,
) {
    private val log = TransferLog(configuration.logger)
    private val reporter = Reporter(name = name, log = log, failures = configuration.failures)
    private val uploads = Uploads(store = store, configuration = configuration, log = log, guard = guard)
    private val downloads = Downloads(store, configuration, guard)
    private val copies = Copies(store = store, configuration = configuration, log = log, guard = guard)
    private val directories = DirectoryTransfers(
        store = store,
        uploads = uploads,
        downloads = downloads,
        configuration = configuration,
    )
    private val activity = Activity()

    /**
     * Uploads [source] to the object [key] of [bucket]: in one request up to the multipart threshold, otherwise in
     * parts, of which [TransferConfiguration.concurrency] travel at once.
     *
     * With checkpoints, a sized upload that fails keeps its parts and resumes with the same bucket, key, size and part
     * size; a part already in S3 is reused only when its size and checksum match the content again.
     *
     * @param bucket the bucket.
     * @param key the key.
     * @param source the content.
     * @param options how the object is written.
     * @return the running transfer; an object that needs parts larger than [TransferBuilder.MAXIMUM_PART_SIZE] or a
     *   stream of more than 10 000 parts fails with `Failure.Refused`, a source file that cannot be read with
     *   `Failure.Storage`.
     * @since 1.0.0
     */
    public fun upload(
        bucket: BucketName,
        key: ObjectKey,
        source: TransferSource,
        options: UploadOptions = UploadOptions(),
    ): TransferJob<PutResult> = started("upload") { tracker ->
        uploads.upload(UploadTarget(bucket, key, options), source, tracker)
    }

    /**
     * Downloads the object [key] of [bucket] to [target], in ranges or, for an object with a composite checksum, in
     * its parts, of which [TransferConfiguration.concurrency] travel at once and arrive in order.
     *
     * @param bucket the bucket.
     * @param key the key.
     * @param target where the content goes.
     * @param versionId the version, or `null` for the current one.
     * @param customerKey the key of an object encrypted with a customer key, or `null`.
     * @return the running transfer, with the head of the object; a checksum that does not match fails with
     *   `Failure.ChecksumMismatch`, an object that changes during the download with a `Failure.Service`, a target
     *   file that cannot be written with `Failure.Storage`.
     * @since 1.0.0
     */
    public fun download(
        bucket: BucketName,
        key: ObjectKey,
        target: TransferTarget,
        versionId: VersionId? = null,
        customerKey: Encryption.CustomerKey? = null,
    ): TransferJob<ObjectHead> = started("download") { tracker ->
        val source = DownloadSource(bucket = bucket, key = key, versionId = versionId, customerKey = customerKey)
        downloads.download(source, target, tracker)
    }

    /**
     * Copies [source] to the object [key] of [bucket] inside S3: in one request up to the multipart threshold,
     * otherwise in parts of copied ranges, all pinned to the version and entity tag of the source.
     *
     * A copy in parts takes the metadata and the media type of [options], or those of the source where [options]
     * names none; a copy in one request keeps the metadata of the source unless [options] names some.
     *
     * @param source the object to copy.
     * @param bucket the bucket of the copy.
     * @param key the key of the copy.
     * @param options how the copy is written.
     * @return the running transfer.
     * @since 1.0.0
     */
    public fun copy(
        source: CopySource,
        bucket: BucketName,
        key: ObjectKey,
        options: UploadOptions = UploadOptions(),
    ): TransferJob<PutResult> = started("copy") { tracker ->
        copies.copy(source, UploadTarget(bucket, key, options), tracker)
    }

    /**
     * Uploads every file below [source], at most [TransferConfiguration.maxDirectoryFiles], to [bucket], each under
     * [prefix] followed by its path below [source] with `/` between the names. Symbolic links are not followed.
     *
     * Small files travel [TransferConfiguration.concurrency] at once, larger ones one after another in parallel parts.
     *
     * @param source the directory.
     * @param bucket the bucket.
     * @param prefix what every key starts with, such as `backups/`.
     * @return the running transfer; a directory with too many files fails with `Failure.Refused` before anything
     *   travels.
     * @since 1.0.0
     */
    public fun uploadDirectory(
        source: TransferDirectory,
        bucket: BucketName,
        prefix: String = "",
    ): TransferJob<DirectoryTransfer> = started("upload-directory") { tracker ->
        directories.upload(source = source, bucket = bucket, prefix = prefix, tracker = tracker)
    }

    /**
     * Downloads every object of [bucket] whose key starts with [prefix], at most
     * [TransferConfiguration.maxDirectoryFiles], to the file below [target] that the rest of its key names.
     *
     * A key that names no path below [target], such as one with `..` in it, fails the transfer with `Failure.Refused`
     * before anything is written, so no object can write outside [target]. Keys that end with `/` are skipped.
     *
     * @param bucket the bucket.
     * @param prefix what every key starts with.
     * @param target the directory.
     * @return the running transfer.
     * @since 1.0.0
     */
    public fun downloadDirectory(
        bucket: BucketName,
        prefix: String,
        target: TransferDirectory,
    ): TransferJob<DirectoryTransfer> = started("download-directory") { tracker ->
        directories.download(bucket = bucket, prefix = prefix, target = target, tracker = tracker)
    }

    /**
     * Refuses new transfers with `Failure.Rejected` and waits for the running ones to end.
     *
     * @param timeout how long to wait.
     * @return whether every running transfer ended in time.
     * @since 1.0.0
     */
    public suspend fun drain(timeout: Duration): Boolean = activity.drain(timeout)

    override fun toString(): String = "Transfer($configuration)"

    private fun <T> started(operation: String, work: suspend (ProgressTracker) -> T): TransferJob<T> {
        val tracker = ProgressTracker()
        if (!activity.entered()) {
            tracker.done()
            return Job(CompletableDeferred(Outcome.Failure(Failure.Rejected(DRAINING))), tracker)
        }
        val deferred = scope.async { outcomeOf(operation, tracker, work) }
        deferred.invokeOnCompletion {
            tracker.done()
            activity.exited()
        }
        return Job(deferred, tracker)
    }

    private suspend fun <T> outcomeOf(
        operation: String,
        tracker: ProgressTracker,
        work: suspend (ProgressTracker) -> T,
    ): Outcome<T, Failure> {
        val mark = TimeSource.Monotonic.markNow()
        val outcome = try {
            attempted { work(tracker) }.fold(
                onSuccess = { result -> Outcome.Success(result) },
                onFailure = { thrown -> Outcome.Failure(reporter.failureOf(operation, thrown)) },
            )
        } finally {
            tracker.done()
        }
        log.finished(
            operation = operation,
            progress = tracker.progress.value,
            failure = (outcome as? Outcome.Failure)?.failure,
            elapsed = mark.elapsedNow(),
        )
        return outcome
    }
}

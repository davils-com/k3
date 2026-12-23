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

import com.davils.k3.client.ViolationCodes
import com.davils.k3.transfer.checkpoint.CheckpointStore
import com.davils.knot.failure.FailureHandler
import com.davils.kore.core.validation.Validatable
import com.davils.kore.core.validation.ValidationScope
import com.davils.kore.kheck.Logger

/**
 * How a [Transfer] works, as a [TransferBuilder] describes it.
 *
 * @since 1.0.0
 */
public class TransferConfiguration internal constructor(builder: TransferBuilder) : Validatable {
    /**
     * The size of a part.
     *
     * @since 1.0.0
     */
    public val partSize: Long = builder.partSize

    /**
     * The size up to which an object travels in one request.
     *
     * @since 1.0.0
     */
    public val multipartThreshold: Long = builder.multipartThreshold

    /**
     * How many parts or files travel at once.
     *
     * @since 1.0.0
     */
    public val concurrency: Int = builder.concurrency

    /**
     * How many files one directory transfer may hold.
     *
     * @since 1.0.0
     */
    public val maxDirectoryFiles: Int = builder.maxDirectoryFiles

    /**
     * How many requests travel at once across every transfer.
     *
     * @since 1.0.0
     */
    public val maxConcurrentParts: Int = builder.maxConcurrentParts

    /**
     * How often a part that arrives corrupted is sent or fetched.
     *
     * @since 1.0.0
     */
    public val partAttempts: Int = builder.partAttempts

    /**
     * Where the checkpoints of multipart uploads are kept, or `null`.
     *
     * @since 1.0.0
     */
    public val checkpoints: CheckpointStore? = builder.checkpoints

    /**
     * The logger of the transfers.
     *
     * At debug it writes every finished transfer with its operation, its outcome, its bytes and parts and how long it
     * took. At warn it writes a checkpoint that was not saved and a multipart upload that was not aborted, whose parts
     * stay in S3 and cost storage until it is. At error it writes a transfer that failed unexpectedly, with the
     * exception as the cause of the record. A record never names a bucket or a key and never carries the content of an
     * object or a text of S3; the message of an exception is that of the code that threw it. A logger that throws never
     * fails a transfer.
     *
     * @since 1.0.0
     */
    public val logger: Logger = builder.logger

    /**
     * The failure handler of Knot that the unexpected failures of the transfers go to, or `null` to only log them.
     *
     * A transfer runs in the background, where nobody sees its failure unless somebody awaits its job. An exception
     * that ends a transfer, such as one of a sink, a flow of chunks or a checkpoint store, is submitted to this handler
     * with an origin of the kind `s3-` followed by the operation, such as `s3-upload` or `s3-download-directory`, and
     * the name of the client followed by `.transfer` as its subject. It is still rethrown by [TransferJob.await]. A
     * failure that a transfer returns as a value and the cancellation of a transfer never go to the handler.
     *
     * The transfer never closes the handler; its owner does, after the transfers ended.
     *
     * @since 1.0.0
     */
    public val failures: FailureHandler? = builder.failures

    override fun ValidationScope.validate() {
        if (partSize !in TransferBuilder.MINIMUM_PART_SIZE..TransferBuilder.MAXIMUM_PART_SIZE) {
            fail(::partSize, "must be from 5 MiB to 1 GiB", ViolationCodes.INVALID_SIZE)
        }
        if (multipartThreshold !in 1..TransferBuilder.MAXIMUM_PART_SIZE) {
            fail(::multipartThreshold, "must be from 1 byte to 1 GiB", ViolationCodes.INVALID_SIZE)
        }
        if (concurrency !in 1..TransferBuilder.MAXIMUM_CONCURRENCY) {
            fail(::concurrency, "must be from 1 to 64", ViolationCodes.INVALID_SIZE)
        }
        if (maxDirectoryFiles < 1) fail(::maxDirectoryFiles, "must be at least 1", ViolationCodes.INVALID_SIZE)
        if (maxConcurrentParts !in 1..TransferBuilder.MAXIMUM_CONCURRENT_PARTS) {
            fail(::maxConcurrentParts, "must be from 1 to 1024", ViolationCodes.INVALID_SIZE)
        }
        if (partAttempts !in 1..TransferBuilder.MAXIMUM_PART_ATTEMPTS) {
            fail(::partAttempts, "must be from 1 to 10", ViolationCodes.INVALID_SIZE)
        }
    }

    override fun toString(): String =
        "TransferConfiguration(partSize=$partSize, multipartThreshold=$multipartThreshold, " +
            "concurrency=$concurrency, maxDirectoryFiles=$maxDirectoryFiles, maxConcurrentParts=$maxConcurrentParts, " +
            "partAttempts=$partAttempts, checkpoints=${checkpoints != null}, failures=${failures != null})"
}

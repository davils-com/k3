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

import com.davils.k3.transfer.checkpoint.CheckpointStore
import com.davils.knot.failure.FailureHandler
import com.davils.kore.core.annotation.DavilsDsl
import com.davils.kore.core.dsl.ValidatingBuilder
import com.davils.kore.kheck.Logger

/**
 * Describes how a [Transfer] splits, parallelises and resumes its work.
 *
 * Every part is held in memory while it travels. However many transfers and directories run at once, at most
 * [maxConcurrentParts] parts travel at the same time, through one bulkhead of kontinuity, so a transfer holds at most
 * about [maxConcurrentParts] times the larger of [partSize] and [multipartThreshold] in requests at once.
 *
 * @since 1.0.0
 */
@DavilsDsl
public class TransferBuilder internal constructor() : ValidatingBuilder<TransferConfiguration>() {
    override val subject: String get() = "transfer"

    /**
     * The size of a part, from [MINIMUM_PART_SIZE] to [MAXIMUM_PART_SIZE]; a larger object is split into larger parts
     * so that it needs no more than 10 000.
     *
     * @since 1.0.0
     */
    public var partSize: Long = DEFAULT_PART_SIZE
        set(value) {
            checkOpen()
            field = value
        }

    /**
     * The size up to which an object travels in one request, from 1 byte to [MAXIMUM_PART_SIZE].
     *
     * @since 1.0.0
     */
    public var multipartThreshold: Long = DEFAULT_PART_SIZE
        set(value) {
            checkOpen()
            field = value
        }

    /**
     * How many parts or files travel at once, from 1 to [MAXIMUM_CONCURRENCY].
     *
     * @since 1.0.0
     */
    public var concurrency: Int = DEFAULT_CONCURRENCY
        set(value) {
            checkOpen()
            field = value
        }

    /**
     * How many files one directory transfer may hold, at least 1; a larger directory or prefix is refused before
     * anything travels.
     *
     * @since 1.0.0
     */
    public var maxDirectoryFiles: Int = DEFAULT_MAX_DIRECTORY_FILES
        set(value) {
            checkOpen()
            field = value
        }

    /**
     * How many requests of parts, single objects or copies may travel at once across every transfer of the [Transfer],
     * from 1 to [MAXIMUM_CONCURRENT_PARTS]. A request waits up to an hour for its turn and then fails as
     * `Failure.Rejected` with the kind `saturated`.
     *
     * @since 1.0.0
     */
    public var maxConcurrentParts: Int = DEFAULT_MAX_CONCURRENT_PARTS
        set(value) {
            checkOpen()
            field = value
        }

    /**
     * How often a part, a single object or a range is sent or fetched, from 1 to [MAXIMUM_PART_ATTEMPTS], when it
     * arrives corrupted: when its checksum does not match, S3 answers `BadDigest` or a range arrives with another size.
     * The retry of kontinuity repeats only such a part, whose bytes are still held in memory; every other failure was
     * already retried by the client as far as its safety allows and ends the transfer.
     *
     * @since 1.0.0
     */
    public var partAttempts: Int = DEFAULT_PART_ATTEMPTS
        set(value) {
            checkOpen()
            field = value
        }

    /**
     * Where the checkpoints of multipart uploads are kept so that an interrupted upload resumes, or `null` to abort
     * every upload that fails.
     *
     * @since 1.0.0
     */
    public var checkpoints: CheckpointStore? = null
        set(value) {
            checkOpen()
            field = value
        }

    /**
     * The logger of the transfers, see [TransferConfiguration.logger]; [Logger.None] unless it is set.
     *
     * @since 1.0.0
     */
    public var logger: Logger = Logger.None
        set(value) {
            checkOpen()
            field = value
        }

    /**
     * Where the unexpected failures of the transfers go, see [TransferConfiguration.failures]; `null` unless it is set.
     *
     * @since 1.0.0
     */
    public var failures: FailureHandler? = null
        set(value) {
            checkOpen()
            field = value
        }

    override fun assemble(): TransferConfiguration = TransferConfiguration(this)

    /**
     * The limits and defaults of a transfer.
     *
     * @since 1.0.0
     */
    public companion object {
        /**
         * The smallest part S3 accepts, 5 MiB.
         *
         * @since 1.0.0
         */
        public const val MINIMUM_PART_SIZE: Long = 5L * 1024 * 1024

        /**
         * The largest part a transfer holds in memory, 1 GiB.
         *
         * @since 1.0.0
         */
        public const val MAXIMUM_PART_SIZE: Long = 1024L * 1024 * 1024

        /**
         * The default size of a part, 8 MiB.
         *
         * @since 1.0.0
         */
        public const val DEFAULT_PART_SIZE: Long = 8L * 1024 * 1024

        /**
         * The default number of parts or files that travel at once.
         *
         * @since 1.0.0
         */
        public const val DEFAULT_CONCURRENCY: Int = 4

        /**
         * The most parts or files that travel at once.
         *
         * @since 1.0.0
         */
        public const val MAXIMUM_CONCURRENCY: Int = 64

        /**
         * The default number of files one directory transfer may hold.
         *
         * @since 1.0.0
         */
        public const val DEFAULT_MAX_DIRECTORY_FILES: Int = 100_000

        /**
         * The default number of requests that travel at once across every transfer.
         *
         * @since 1.0.0
         */
        public const val DEFAULT_MAX_CONCURRENT_PARTS: Int = 16

        /**
         * The most requests that may travel at once across every transfer.
         *
         * @since 1.0.0
         */
        public const val MAXIMUM_CONCURRENT_PARTS: Int = 1024

        /**
         * The default number of attempts of a part that arrives corrupted.
         *
         * @since 1.0.0
         */
        public const val DEFAULT_PART_ATTEMPTS: Int = 3

        /**
         * The most attempts of a part that arrives corrupted.
         *
         * @since 1.0.0
         */
        public const val MAXIMUM_PART_ATTEMPTS: Int = 10
    }
}

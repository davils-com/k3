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

package com.davils.k3.client.objects

import com.davils.k3.core.contract.select.SelectProgress
import com.davils.k3.core.contract.select.SelectStats
import kotlinx.io.bytestring.ByteString

/**
 * An event of S3 Select, in the order S3 sends them.
 *
 * @since 1.0.0
 */
public sealed interface SelectEvent {
    /**
     * Records of the result, in the format the request asked for; a record may span several events.
     *
     * @property payload the bytes of the records.
     * @since 1.0.0
     */
    public class Records(public val payload: ByteString) : SelectEvent {
        override fun equals(other: Any?): Boolean = other is Records && other.payload == payload

        override fun hashCode(): Int = payload.hashCode()

        override fun toString(): String = "SelectEvent.Records(size=${payload.size})"
    }

    /**
     * How many bytes the selection scanned, processed and returned in all.
     *
     * @property stats the numbers.
     * @since 1.0.0
     */
    public class Stats(public val stats: SelectStats) : SelectEvent {
        override fun equals(other: Any?): Boolean = other is Stats && other.stats == stats

        override fun hashCode(): Int = stats.hashCode()

        override fun toString(): String = "SelectEvent.Stats($stats)"
    }

    /**
     * How far the selection got, if the request asked for progress.
     *
     * @property progress the numbers.
     * @since 1.0.0
     */
    public class Progress(public val progress: SelectProgress) : SelectEvent {
        override fun equals(other: Any?): Boolean = other is Progress && other.progress == progress

        override fun hashCode(): Int = progress.hashCode()

        override fun toString(): String = "SelectEvent.Progress($progress)"
    }

    /**
     * A sign of life during a long scan.
     *
     * @since 1.0.0
     */
    public object Continuation : SelectEvent {
        override fun toString(): String = "SelectEvent.Continuation"
    }

    /**
     * The end of the selection: every record was sent.
     *
     * @since 1.0.0
     */
    public object End : SelectEvent {
        override fun toString(): String = "SelectEvent.End"
    }
}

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

package com.davils.k3.transfer.internal.engine

import com.davils.k3.core.failure.Failure
import com.davils.k3.transfer.fixture.TINY
import com.davils.k3.transfer.fixture.bytesOf
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import kotlinx.coroutines.flow.flowOf

private const val LIMIT: Long = TINY + 2L

class ChunksTest : FunSpec({
    test("join chunks up to their limit and refuse one byte more") {
        Chunks.joined(flowOf(bytesOf(TINY), bytesOf(2)), limit = LIMIT).size shouldBe LIMIT

        val fault = shouldThrow<Fault> { Chunks.joined(flowOf(bytesOf(TINY), bytesOf(TINY)), limit = LIMIT) }
        fault.failure.shouldBeInstanceOf<Failure.TooLarge>().limit shouldBe LIMIT
    }
})

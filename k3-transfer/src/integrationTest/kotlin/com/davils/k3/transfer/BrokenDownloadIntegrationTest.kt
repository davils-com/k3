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

import com.davils.k3.core.failure.Failure
import com.davils.k3.core.model.ObjectKey
import com.davils.k3.fixture.client.TestClients
import com.davils.k3.fixture.server.BrokenAnswer
import com.davils.k3.fixture.server.BrokenServer
import com.davils.k3.fixture.server.Ending
import com.davils.kore.core.outcome.Outcome
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldBeEmpty
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.currentCoroutineContext

private const val SIZE: Int = 100_000
private const val ROUNDS: Int = 10
private const val LINE_END: String = "\r\n"
private const val LENGTH: String = "Content-Length: $SIZE$LINE_END"

private val key: ObjectKey = ObjectKey.parse("report")
private val head: BrokenAnswer =
    BrokenAnswer("HTTP/1.1 200 OK$LINE_END${LENGTH}Connection: close$LINE_END", ByteArray(0), Ending.Closed)

private fun cut(ending: Ending): BrokenAnswer {
    val range = "Content-Range: bytes 0-${SIZE - 1}/$SIZE$LINE_END"
    return BrokenAnswer("HTTP/1.1 206 Partial Content$LINE_END$LENGTH$range", ByteArray(SIZE / 2), ending)
}

class BrokenDownloadIntegrationTest : FunSpec({
    listOf(Ending.Closed, Ending.Reset).forEach { ending ->
        test("a download whose connection broke never counts as whole when the server ends it as $ending") {
            val answers = { request: Int -> head.takeIf { request % 2 == 1 } ?: cut(ending) }
            val outcomes = List(ROUNDS) {
                val broken = BrokenServer(answer = answers)
                broken.started().use { server ->
                    TestClients.broken(server).use { client ->
                        val transfers = transfer(client, CoroutineScope(currentCoroutineContext()))
                        transfers.download(TestClients.bucket(), key, TransferTarget.Sink { }).await()
                    }
                }
            }

            outcomes.filterNot { end -> (end as? Outcome.Failure)?.failure is Failure.Transport }.shouldBeEmpty()
        }
    }
})

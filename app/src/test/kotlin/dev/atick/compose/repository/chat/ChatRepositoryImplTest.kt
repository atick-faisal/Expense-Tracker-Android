/*
 * Copyright 2026 Atick Faisal
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     https://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package dev.atick.compose.repository.chat

import dev.atick.compose.repository.unused
import dev.atick.gemini.data.GeminiDataSource
import dev.atick.gemini.data.GeminiException
import dev.atick.gemini.data.GeminiRateLimiter
import dev.atick.storage.room.data.ChatDataSource
import dev.atick.storage.room.models.ChatEntity
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class ChatRepositoryImplTest {
    private val events = mutableListOf<String>()
    private var failure: GeminiException? = null

    private val repository = ChatRepositoryImpl(
        expenseDataSource = unused(),
        analysisDataSource = unused(),
        budgetDataSource = unused(),
        chatDataSource = object : ChatDataSource by unused() {
            override suspend fun insertMessage(chatEntity: ChatEntity) {
                events += "save ${chatEntity.text}"
            }
        },
        geminiDataSource = object : GeminiDataSource by unused() {
            override suspend fun sendChatMessage(message: String): String {
                events += "request"
                failure?.let { throw it }
                return "answer"
            }
        },
        geminiRateLimiter = object : GeminiRateLimiter {
            override suspend fun checkAndDelay() {
                events += "rate limit"
            }
        },
    )

    @Test
    fun `shows the question, then waits for the rate limit before the request`() = runTest {
        repository.sendMessage("question")

        assertEquals(listOf("save question", "rate limit", "request", "save answer"), events)
    }

    @Test
    fun `returns the Gemini error when the request fails`() = runTest {
        failure = GeminiException.QuotaExceeded("test")

        val result = repository.sendMessage("question")

        assertEquals(failure, result.exceptionOrNull())
        assertEquals(listOf("save question", "rate limit", "request"), events)
    }
}

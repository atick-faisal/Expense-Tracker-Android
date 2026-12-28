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
import dev.atick.core.utils.MonthInfo
import dev.atick.gemini.data.GeminiDataSource
import dev.atick.gemini.data.GeminiException
import dev.atick.gemini.data.GeminiRateLimiter
import dev.atick.gemini.models.AiChatMessage
import dev.atick.gemini.models.AiChatSender
import dev.atick.storage.room.data.AnalysisDataSource
import dev.atick.storage.room.data.BudgetDataSource
import dev.atick.storage.room.data.ChatDataSource
import dev.atick.storage.room.data.ExpenseDataSource
import dev.atick.storage.room.models.ChatEntity
import dev.atick.storage.room.models.ExpenseAnalysis
import dev.atick.storage.room.models.ExpenseEntity
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class ChatRepositoryImplTest {
    private val events = mutableListOf<String>()
    private var failure: GeminiException? = null
    private var newestFirst = emptyList<ChatEntity>()
    private var sentHistory = emptyList<AiChatMessage>()

    private val repository = ChatRepositoryImpl(
        expenseDataSource = object : ExpenseDataSource by unused() {
            override fun getRecurringExpenses() = flowOf(emptyList<ExpenseEntity>())
        },
        analysisDataSource = object : AnalysisDataSource by unused() {
            override fun getTotalSpending(startDate: Long, endDate: Long) = flowOf(0.0)

            override fun getCategoryAnalyses(startDate: Long, endDate: Long, topN: Int) =
                flowOf(emptyList<ExpenseAnalysis>())

            override fun getMerchantAnalyses(startDate: Long, endDate: Long, topN: Int) =
                flowOf(emptyList<ExpenseAnalysis>())
        },
        budgetDataSource = object : BudgetDataSource by unused() {
            override fun getBudgetForMonth(month: Long) = flowOf(null)
        },
        chatDataSource = object : ChatDataSource by unused() {
            override suspend fun getRecentMessages(limit: Int) = newestFirst

            override suspend fun insertMessage(chatEntity: ChatEntity) {
                events += "save ${chatEntity.text}"
            }
        },
        geminiDataSource = object : GeminiDataSource by unused() {
            override suspend fun initializeChat(messages: List<AiChatMessage>, context: String) {
                sentHistory = messages
            }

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
    fun `sends the history to Gemini oldest first`() = runTest {
        newestFirst = listOf(
            ChatEntity(text = "answer", isFromUser = false, timestamp = 2),
            ChatEntity(text = "question", isFromUser = true, timestamp = 1),
        )

        repository.initializeChat(MonthInfo("", 0, 0, 0), historyDepth = 2).getOrThrow()

        assertEquals(
            listOf(
                AiChatMessage("question", AiChatSender.USER),
                AiChatMessage("answer", AiChatSender.MODEL),
            ),
            sentHistory,
        )
    }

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

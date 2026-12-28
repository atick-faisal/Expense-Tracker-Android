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

package dev.atick.compose.repository.expenses

import dev.atick.compose.repository.unused
import dev.atick.gemini.data.GeminiDataSource
import dev.atick.gemini.data.GeminiException
import dev.atick.gemini.data.GeminiRateLimiter
import dev.atick.gemini.models.AiCurrencyType
import dev.atick.gemini.models.AiExpense
import dev.atick.gemini.models.AiExpenseCategory
import dev.atick.gemini.models.AiSMS
import dev.atick.sms.data.SMSDataSource
import dev.atick.sms.models.SMSMessage
import dev.atick.storage.room.data.BudgetDataSource
import dev.atick.storage.room.data.ExpenseDataSource
import dev.atick.storage.room.models.BudgetEntity
import dev.atick.storage.room.models.ExpenseEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExpensesRepositoryImplTest {
    private val gemini = FakeGeminiDataSource()
    private val expenses = FakeExpenseDataSource()
    private var countedRequests = 0

    private val repository = ExpensesRepositoryImpl(
        geminiDataSource = gemini,
        geminiRateLimiter = object : GeminiRateLimiter {
            override suspend fun checkAndDelay() {
                countedRequests++
            }
        },
        smsDataSource = FakeSMSDataSource(listOf(sms("first"), sms("second"), sms("third"))),
        expenseDataSource = expenses,
        budgetDataSource = FakeBudgetDataSource(),
        taskManager = unused(),
    )

    @Test
    fun `saves every SMS when nothing fails`() = runTest {
        repository.syncExpensesFromSms().collect()

        assertEquals(listOf("first", "second", "third"), expenses.savedMerchants)
    }

    @Test
    fun `prepares Gemini once for each sync`() = runTest {
        repository.syncExpensesFromSms().collect()
        assertEquals(1, gemini.initializations)

        repository.syncExpensesFromSms().collect()
        assertEquals(2, gemini.initializations)
    }

    @Test
    fun `stops at the failed SMS when Gemini stays unavailable`() = runTest {
        listOf(
            GeminiException.QuotaExceeded("test"),
            GeminiException.Server("test"),
            GeminiException.RequestTimeout("test"),
            GeminiException.Network("test"),
        ).forEach { error ->
            reset()
            gemini.failures["second"] = List(GeminiRateLimiter.MAX_RETRIES) { error }

            val result = runCatching { repository.syncExpensesFromSms().collect() }

            assertEquals(error, result.exceptionOrNull())
            assertEquals(listOf("first"), expenses.savedMerchants)
            assertEquals(listOf("first", "second", "second", "second"), gemini.requests)
        }
    }

    @Test
    fun `continues when Gemini recovers within the allowed attempts`() = runTest {
        gemini.failures["second"] =
            List(GeminiRateLimiter.MAX_RETRIES - 1) { GeminiException.Server("test") }

        repository.syncExpensesFromSms().collect()

        assertEquals(listOf("first", "second", "third"), expenses.savedMerchants)
    }

    @Test
    fun `counts every retry against the rate limit`() = runTest {
        gemini.failures["second"] =
            List(GeminiRateLimiter.MAX_RETRIES - 1) { GeminiException.QuotaExceeded("test") }

        repository.syncExpensesFromSms().collect()

        assertEquals(listOf("first", "second", "second", "second", "third"), gemini.requests)
        assertEquals(gemini.requests.size, countedRequests)
    }

    @Test
    fun `skips only the SMS that Gemini cannot process`() = runTest {
        listOf(
            GeminiException.PromptBlocked("test"),
            GeminiException.ResponseStopped("test"),
            GeminiException.Serialization("test"),
        ).forEach { error ->
            reset()
            gemini.failures["second"] = listOf(error)

            repository.syncExpensesFromSms().collect()

            assertEquals(listOf("first", "third"), expenses.savedMerchants)
            assertEquals(listOf("first", "second", "third"), gemini.requests)
        }
    }

    @Test
    fun `stops without retrying when Gemini is not set up correctly`() = runTest {
        gemini.failures["first"] = listOf(GeminiException.InvalidAPIKey("test"))

        val result = runCatching { repository.syncExpensesFromSms().collect() }

        assertTrue(result.exceptionOrNull() is GeminiException.InvalidAPIKey)
        assertEquals(emptyList<String>(), expenses.savedMerchants)
        assertEquals(listOf("first"), gemini.requests)
    }

    private fun reset() {
        gemini.failures.clear()
        gemini.requests.clear()
        expenses.savedMerchants.clear()
    }

    private fun sms(body: String) =
        SMSMessage(id = 0, address = "QNB", body = body, date = 0, type = 1)
}

/**
 * Returns an expense whose merchant is the SMS body, after throwing any failures set for that SMS.
 */
private class FakeGeminiDataSource : GeminiDataSource by unused() {
    val failures = mutableMapOf<String, List<GeminiException>>()
    val requests = mutableListOf<String>()
    var initializations = 0

    override suspend fun initializeExtraction() {
        initializations++
    }

    override suspend fun getExpenseFromSMS(aiSMS: AiSMS): AiExpense {
        check(initializations > 0) { "initializeExtraction was not called" }
        val earlierRequests = requests.count { it == aiSMS.body }
        requests += aiSMS.body
        failures[aiSMS.body]?.getOrNull(earlierRequests)?.let { throw it }

        return AiExpense(
            amount = 1.0,
            currency = AiCurrencyType.QAR,
            merchant = aiSMS.body,
            category = AiExpenseCategory.FOOD,
        )
    }
}

private class FakeExpenseDataSource : ExpenseDataSource by unused() {
    val savedMerchants = mutableListOf<String>()

    override suspend fun getLastExpenseTime(): Long = 0

    override suspend fun insertExpense(expense: ExpenseEntity): Long {
        savedMerchants += expense.merchant
        return savedMerchants.size.toLong()
    }
}

private class FakeSMSDataSource(private val messages: List<SMSMessage>) : SMSDataSource {
    override suspend fun querySMS(
        senderNames: List<String>,
        keywords: List<String>?,
        ignoreWords: List<String>?,
        startDate: Long?,
        endDate: Long,
    ): List<SMSMessage> = messages
}

private class FakeBudgetDataSource : BudgetDataSource by unused() {
    override fun getBudgetForMonth(month: Long): Flow<BudgetEntity?> = flowOf(null)
}

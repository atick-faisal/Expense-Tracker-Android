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

package dev.atick.gemini.utils

import dev.atick.gemini.data.GeminiException
import dev.atick.gemini.models.AiCurrencyType
import dev.atick.gemini.models.AiExpenseCategory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class ExpenseParserTest {
    @Test
    fun `parses a valid expense`() {
        val expense = ExpenseParser.parseExpense(
            """{"amount": 12.5, "currency": "QAR", "merchant": "LULU", "category": "FOOD"}""",
        )

        assertEquals(12.5, expense.amount, 0.0)
        assertEquals(AiCurrencyType.QAR, expense.currency)
        assertEquals("LULU", expense.merchant)
        assertEquals(AiExpenseCategory.FOOD, expense.category)
    }

    @Test
    fun `reports bad responses as serialization errors`() {
        val badResponses = listOf(
            "",
            "Sorry, I cannot help with that.",
            // Cut off by the output limit
            """{"amount": 12.5, "currency": "QA""",
            // Missing fields
            """{"amount": 12.5}""",
            // Unknown currency
            """{"amount": 12.5, "currency": "XYZ", "merchant": "LULU", "category": "FOOD"}""",
        )

        badResponses.forEach { response ->
            assertThrows(response, GeminiException.Serialization::class.java) {
                ExpenseParser.parseExpense(response)
            }
        }
    }
}

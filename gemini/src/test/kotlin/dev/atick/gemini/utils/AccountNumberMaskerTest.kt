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

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * The messages here are made up. They are not real SMS from any bank.
 */
class AccountNumberMaskerTest {
    @Test
    fun `masks card numbers`() {
        assertMasked("Card 4567890123456789 used", "Card **** used")
        assertMasked("Card 4567 8901 2345 6789 used", "Card **** used")
        assertMasked("Card 4567-8901-2345-6789 used", "Card **** used")
        assertMasked("Card 3782 822463 10005 used", "Card **** used")
    }

    @Test
    fun `masks account numbers`() {
        assertMasked("from A/C 0013-001234-001.", "from A/C ****.")
        assertMasked("from A/C No.20012345678 today", "from A/C No.**** today")
        assertMasked("from A/C 12345678", "from A/C ****")
    }

    @Test
    fun `masks an IBAN without touching the merchant after it`() {
        assertMasked(
            "Paid from QA58DOHB00001234567890ABCDEFG AT LULU",
            "Paid from **** AT LULU",
        )
        assertMasked(
            "Paid from QA58 DOHB 0000 1234 5678 90AB CDEF G AT LULU",
            "Paid from **** AT LULU",
        )
    }

    @Test
    fun `masks every number in a message`() {
        assertMasked(
            "Card 4567890123456789 linked to A/C 0013-001234-001",
            "Card **** linked to A/C ****",
        )
    }

    @Test
    fun `keeps an amount next to a masked number`() {
        assertMasked("4567 8901 2345 6789 500.00 QAR", "**** 500.00 QAR")
        assertMasked("QAR 1,500 4567 8901 2345 6789", "QAR 1,500 ****")
        assertMasked("4567890123456789 1,500.00 QAR", "**** 1,500.00 QAR")
    }

    @Test
    fun `keeps amounts`() {
        assertUnchanged("Purchase of QAR 45.00")
        assertUnchanged("Purchase of QAR 1,234,567.89")
        assertUnchanged("Purchase of BDT 12345678.50")
    }

    @Test
    fun `keeps dates and times`() {
        assertUnchanged("on 12/05/2025 14:30:59")
        assertUnchanged("on 12-05-2025 14:30")
        assertUnchanged("on 2025-05-12 14:30")
        assertUnchanged("on 12 May 2025")
    }

    @Test
    fun `keeps merchant names`() {
        assertUnchanged("at CARREFOUR 123 DOHA")
        assertUnchanged("at 7-ELEVEN STORE 1024")
    }

    @Test
    fun `keeps numbers the bank already masked`() {
        assertUnchanged("card ****1234")
        assertUnchanged("card 4567XXXXXXXX1234")
        assertUnchanged("card ending 1234")
    }

    @Test
    fun `masks only the card number in a full message`() {
        assertMasked(
            "Purchase of QAR 45.00 with card 4567890123456789 at CARREFOUR on 12-05-2025 " +
                "14:30. Balance QAR 1,234.56",
            "Purchase of QAR 45.00 with card **** at CARREFOUR on 12-05-2025 " +
                "14:30. Balance QAR 1,234.56",
        )
    }

    private fun assertMasked(text: String, expected: String) {
        assertEquals(expected, AccountNumberMasker.mask(text))
    }

    private fun assertUnchanged(text: String) = assertMasked(text, expected = text)
}

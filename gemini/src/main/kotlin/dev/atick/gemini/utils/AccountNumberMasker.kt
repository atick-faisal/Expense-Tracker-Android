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

/**
 * Utility class to mask card and account numbers in SMS text before it leaves the device.
 *
 * It matches on the shape of a number, because each bank words its messages differently. Phone
 * and reference numbers with the same shape are masked too, which is harmless: none of them are
 * needed to extract an expense.
 */
object AccountNumberMasker {
    private const val MASK = "****"

    /**
     * A Qatari IBAN, compact or in groups of four: QA, 2 check digits, 4 letters, 21 characters.
     * The exact length stops the match from running on into a merchant name.
     */
    private val IBAN = Regex("""\bQA\d{2} ?[A-Z]{4}(?: ?[A-Z0-9]){21}\b""")

    /**
     * Three or more groups of digits, such as 4567 8901 2345 6789 or 0013-001234-001. Each group
     * needs 3 digits so that dates like 12-05-2025 do not match. The lookarounds keep the match
     * from taking part of an amount next to the number.
     */
    private val GROUPED_NUMBER =
        Regex("""(?<!\d)(?<!\d[.,])\d{3,}+(?:[ -]\d{3,}+){2,}(?![.,]\d)""")

    /**
     * An unbroken run of 8 or more digits, unless it has 1 or 2 decimals and so is an amount.
     */
    private val LONG_NUMBER = Regex("""\d{8,}+(?!\.\d{1,2}(?!\d))""")

    /**
     * Masks the card and account numbers in the given text.
     *
     * Numbers the bank has already masked, such as ****1234, are left as they are.
     *
     * @param text The text to mask.
     * @return The text with each card and account number replaced by asterisks.
     */
    fun mask(text: String): String {
        return listOf(IBAN, GROUPED_NUMBER, LONG_NUMBER)
            .fold(text) { masked, pattern -> masked.replace(pattern, MASK) }
    }
}

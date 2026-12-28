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

package dev.atick.gemini.data

import dev.atick.gemini.data.GeminiRateLimiter.Companion.MAX_REQUESTS
import dev.atick.gemini.data.GeminiRateLimiter.Companion.WINDOW_MS
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class GeminiRateLimiterImplTest {
    @Test
    fun `does not wait below the limit`() = runTest {
        val limiter = limiter()

        repeat(MAX_REQUESTS) { limiter.checkAndDelay() }

        assertEquals(0L, currentTime)
    }

    @Test
    fun `waits until the oldest request leaves the window`() = runTest {
        val limiter = limiter()
        limiter.checkAndDelay()
        delay(1_000)
        repeat(MAX_REQUESTS - 1) { limiter.checkAndDelay() }

        limiter.checkAndDelay()
        assertEquals(WINDOW_MS, currentTime)

        limiter.checkAndDelay()
        assertEquals(WINDOW_MS + 1_000, currentTime)
    }

    @Test
    fun `counts a delayed request from when it was sent`() = runTest {
        val limiter = limiter()

        // The first batch is sent at once, the second after one window, the third after two
        repeat(2 * MAX_REQUESTS) { limiter.checkAndDelay() }
        assertEquals(WINDOW_MS, currentTime)

        limiter.checkAndDelay()
        assertEquals(2 * WINDOW_MS, currentTime)
    }

    @Test
    fun `sync and chat cannot take the same slot`() = runTest {
        val limiter = limiter()
        val sentAt = mutableListOf<Long>()

        repeat(2) {
            launch {
                repeat(MAX_REQUESTS) {
                    limiter.checkAndDelay()
                    sentAt += currentTime
                }
            }
        }
        advanceUntilIdle()

        assertEquals(List(MAX_REQUESTS) { 0L } + List(MAX_REQUESTS) { WINDOW_MS }, sentAt)
    }

    private fun TestScope.limiter() = GeminiRateLimiterImpl(now = { currentTime })
}

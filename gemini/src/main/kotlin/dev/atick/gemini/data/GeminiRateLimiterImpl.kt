/*
 * Copyright 2024 Atick Faisal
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

import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Implementation of [GeminiRateLimiter] that uses a sliding window algorithm to rate limit requests.
 *
 * @param now Returns the current time in milliseconds.
 */
class GeminiRateLimiterImpl(
    private val now: () -> Long = System::currentTimeMillis,
) : GeminiRateLimiter {
    /**
     * List of request timestamps.
     */
    private val requestTimestamps = mutableListOf<Long>()

    /**
     * Sync and chat share this limiter. Holding the lock during the wait makes them take turns, so
     * two callers cannot use the same free slot.
     */
    private val mutex = Mutex()

    /**
     * Checks if the rate limit has been reached and delays the request if necessary.
     */
    override suspend fun checkAndDelay() {
        mutex.withLock {
            val currentTime = now()

            // Remove old timestamps outside the window
            requestTimestamps.removeAll { it <= currentTime - GeminiRateLimiter.WINDOW_MS }

            if (requestTimestamps.size >= GeminiRateLimiter.MAX_REQUESTS) {
                // Wait until the oldest request leaves the window
                delay(requestTimestamps.first() + GeminiRateLimiter.WINDOW_MS - currentTime)
            }

            // Read the time again, because the request is sent after the wait
            requestTimestamps.add(now())
        }
    }
}

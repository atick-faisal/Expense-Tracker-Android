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

import com.google.firebase.ai.type.FirebaseAIException
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.UnknownException
import dev.atick.gemini.data.GeminiException.FailureKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.net.UnknownHostException

class GeminiExceptionTest {
    @Test
    fun `quota and server errors mean Gemini is unavailable`() {
        assertUnavailable(firebaseException<QuotaExceededException>())
        // A retired model also arrives as a ServerException
        assertUnavailable(firebaseException<ServerException>())
    }

    @Test
    fun `a lost connection means Gemini is unavailable`() {
        val exception = firebaseException<UnknownException>(UnknownHostException())

        assertTrue(exception.toGeminiException() is GeminiException.Network)
        assertUnavailable(exception)
    }

    @Test
    fun `other unknown errors are not retried`() {
        val exception = firebaseException<UnknownException>(IllegalArgumentException())

        assertEquals(FailureKind.SETUP, exception.toGeminiException().failureKind)
    }

    private fun assertUnavailable(exception: FirebaseAIException) {
        assertEquals(FailureKind.UNAVAILABLE, exception.toGeminiException().failureKind)
    }

    /**
     * The SDK keeps its exception constructors internal, so they are only reachable by reflection.
     */
    private inline fun <reified T : FirebaseAIException> firebaseException(
        cause: Throwable? = null,
    ): T = T::class.java
        .getDeclaredConstructor(String::class.java, Throwable::class.java)
        .newInstance("test", cause)
}

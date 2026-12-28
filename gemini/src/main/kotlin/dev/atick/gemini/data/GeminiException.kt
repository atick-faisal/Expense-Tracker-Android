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

import com.google.firebase.ai.type.FirebaseAIException
import com.google.firebase.ai.type.InvalidAPIKeyException
import com.google.firebase.ai.type.InvalidStateException
import com.google.firebase.ai.type.PromptBlockedException
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ResponseStoppedException
import com.google.firebase.ai.type.SerializationException
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.UnsupportedUserLocationException
import kotlinx.coroutines.TimeoutCancellationException
import java.io.IOException

/**
 * A sealed class that represents the exceptions that can occur during a Gemini AI operation.
 *
 * @param message The message to display for the exception.
 * @param cause The cause of the exception.
 */
sealed class GeminiException(message: String? = null, cause: Throwable? = null) :
    Exception(message, cause) {
    /**
     * Represents an exception that occurs during serialization.
     *
     * @param message The message to display for the exception.
     * @param cause The cause of the exception.
     */
    class Serialization(message: String, cause: Throwable? = null) : GeminiException(message, cause)

    /**
     * Represents an exception that occurs on the server.
     *
     * @param message The message to display for the exception.
     * @param cause The cause of the exception.
     */
    class Server(message: String, cause: Throwable? = null) : GeminiException(message, cause)

    /**
     * Represents an exception that occurs due to an invalid API key.
     *
     * @param message The message to display for the exception.
     */
    class InvalidAPIKey(message: String) : GeminiException(message)

    /**
     * Represents an exception that occurs when a prompt is blocked.
     *
     * @param message The message to display for the exception.
     * @param cause The cause of the exception.
     */
    class PromptBlocked(message: String, cause: Throwable? = null) : GeminiException(message, cause)

    /**
     * Represents an exception that occurs when the user location is unsupported.
     *
     * @param message The message to display for the exception.
     * @param cause The cause of the exception.
     */
    class UnsupportedUserLocation(message: String, cause: Throwable? = null) :
        GeminiException(message, cause)

    /**
     * Represents an exception that occurs due to an invalid state.
     *
     * @param message The message to display for the exception.
     * @param cause The cause of the exception.
     */
    class InvalidState(message: String, cause: Throwable? = null) : GeminiException(message, cause)

    /**
     * Represents an exception that occurs when the response is stopped.
     *
     * @param message The message to display for the exception.
     * @param cause The cause of the exception.
     */
    class ResponseStopped(message: String, cause: Throwable? = null) :
        GeminiException(message, cause)

    /**
     * Represents an exception that occurs when the request times out.
     *
     * @param message The message to display for the exception.
     * @param cause The cause of the exception.
     */
    class RequestTimeout(message: String, cause: Throwable? = null) :
        GeminiException(message, cause)

    /**
     * Represents an exception that occurs when the quota is exceeded.
     *
     * @param message The message to display for the exception.
     * @param cause The cause of the exception.
     */
    class QuotaExceeded(message: String, cause: Throwable? = null) : GeminiException(message, cause)

    /**
     * Represents an exception that occurs when the connection to Gemini fails.
     *
     * @param message The message to display for the exception.
     * @param cause The cause of the exception.
     */
    class Network(message: String, cause: Throwable? = null) : GeminiException(message, cause)

    /**
     * Represents an exception that occurs when the error is unknown.
     *
     * @param message The message to display for the exception.
     * @param cause The cause of the exception.
     */
    class Unknown(message: String, cause: Throwable? = null) : GeminiException(message, cause)

    /**
     * What the caller should do about this exception.
     */
    val failureKind: FailureKind
        get() = when (this) {
            is QuotaExceeded,
            is Server,
            is RequestTimeout,
            is Network,
            -> FailureKind.UNAVAILABLE

            is PromptBlocked,
            is ResponseStopped,
            is Serialization,
            -> FailureKind.UNPROCESSABLE

            is InvalidAPIKey,
            is UnsupportedUserLocation,
            is InvalidState,
            is Unknown,
            -> FailureKind.SETUP
        }

    /**
     * Groups the exceptions by how to recover from them.
     */
    enum class FailureKind {
        /**
         * Gemini cannot be used right now. The same request may work later.
         */
        UNAVAILABLE,

        /**
         * Gemini cannot handle this one request. Other requests are not affected.
         */
        UNPROCESSABLE,

        /**
         * The app or project is not set up correctly, so waiting will not help.
         */
        SETUP,
    }
}

/**
 * Converts a throwable to a Gemini exception.
 *
 * @return The Gemini exception.
 */
fun Throwable.toGeminiException(): GeminiException {
    return when (this) {
        is FirebaseAIException ->
            when (this) {
                is SerializationException -> GeminiException.Serialization(message ?: "", cause)
                is ServerException -> GeminiException.Server(message ?: "", cause)
                is InvalidAPIKeyException -> GeminiException.InvalidAPIKey(message ?: "")
                is PromptBlockedException -> GeminiException.PromptBlocked(message ?: "", cause)
                is UnsupportedUserLocationException -> GeminiException.UnsupportedUserLocation(
                    message ?: "",
                    cause,
                )
                is InvalidStateException -> GeminiException.InvalidState(message ?: "", cause)
                is ResponseStoppedException -> GeminiException.ResponseStopped(message ?: "", cause)
                is RequestTimeoutException -> GeminiException.RequestTimeout(message ?: "", cause)
                is QuotaExceededException -> GeminiException.QuotaExceeded(message ?: "", cause)
                // The SDK has no type for a lost connection. It wraps the IOException instead
                else -> if (cause is IOException) {
                    GeminiException.Network(message ?: "", cause)
                } else {
                    GeminiException.Unknown(message ?: "Unknown error occurred", cause)
                }
            }

        is TimeoutCancellationException ->
            GeminiException.RequestTimeout("The request failed to complete in the allotted time.")

        else -> GeminiException.Unknown("Something unexpected happened.", this)
    }
}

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

import dev.atick.core.utils.suspendRunCatching
import kotlinx.coroutines.withTimeoutOrNull
import timber.log.Timber
import javax.inject.Inject

/**
 * Decides which Gemini model to use: the remote name, then the last fetched name, then
 * [DEFAULT_MODEL_NAME].
 *
 * @param modelNameDataSource The remote source for the model name.
 */
class ModelNameProvider
@Inject
constructor(
    private val modelNameDataSource: ModelNameDataSource,
) {
    /**
     * Gets the name of the model to use for both SMS extraction and chat.
     *
     * A failed or slow refresh is not an error, because it must never block a sync.
     *
     * @return The model name.
     */
    suspend fun getModelName(): String {
        suspendRunCatching {
            withTimeoutOrNull(REFRESH_TIMEOUT_MS) { modelNameDataSource.refresh() }
                ?: Timber.w("Timed out refreshing the model name")
        }.onFailure { Timber.w(it, "Could not refresh the model name") }

        return modelNameDataSource.getLastFetchedName().trim().ifEmpty { DEFAULT_MODEL_NAME }
    }

    companion object {
        /**
         * Used until a name has been fetched.
         *
         * Use a stable model here: Google can shut down preview models within weeks.
         * See https://firebase.google.com/docs/ai-logic/models
         */
        const val DEFAULT_MODEL_NAME = "gemini-3.5-flash-lite"

        /**
         * How long to wait for a refresh. Remote Config itself waits up to a minute.
         */
        const val REFRESH_TIMEOUT_MS = 10_000L
    }
}

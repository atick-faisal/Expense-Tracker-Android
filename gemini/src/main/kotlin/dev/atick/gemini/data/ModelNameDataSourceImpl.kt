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

import com.google.firebase.Firebase
import com.google.firebase.remoteconfig.remoteConfig
import kotlinx.coroutines.tasks.await
import javax.inject.Inject

/**
 * Implementation of [ModelNameDataSource] that uses Firebase Remote Config.
 *
 * Remote Config caches a successful fetch for 12 hours, so refreshing often does not cost a
 * request each time.
 * See https://firebase.google.com/docs/ai-logic/change-model-name-remotely
 */
class ModelNameDataSourceImpl
@Inject
constructor() : ModelNameDataSource {
    /**
     * Fetches the latest model name. Throws if the fetch fails.
     */
    override suspend fun refresh() {
        Firebase.remoteConfig.fetchAndActivate().await()
    }

    /**
     * Gets the last fetched model name, including one fetched before the app restarted.
     *
     * @return The model name, or an empty string if there is none.
     */
    override fun getLastFetchedName(): String {
        return Firebase.remoteConfig.getString(MODEL_NAME_KEY)
    }

    private companion object {
        /**
         * The name of the parameter in the Firebase console.
         */
        const val MODEL_NAME_KEY = "model_name"
    }
}

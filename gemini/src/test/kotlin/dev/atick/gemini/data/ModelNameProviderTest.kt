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

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException

class ModelNameProviderTest {
    private val dataSource = FakeModelNameDataSource()
    private val provider = ModelNameProvider(dataSource)

    @Test
    fun `uses the remote name`() = runTest {
        dataSource.onRefresh = { dataSource.storedName = "remote" }

        assertEquals("remote", provider.getModelName())
    }

    @Test
    fun `picks up a changed name without a restart`() = runTest {
        dataSource.onRefresh = { dataSource.storedName = "old" }
        provider.getModelName()
        dataSource.onRefresh = { dataSource.storedName = "new" }

        assertEquals("new", provider.getModelName())
    }

    @Test
    fun `uses the last fetched name when the refresh fails`() = runTest {
        dataSource.storedName = "last"
        dataSource.onRefresh = { throw IOException() }

        assertEquals("last", provider.getModelName())
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun `uses the last fetched name when the refresh hangs`() = runTest {
        dataSource.storedName = "last"
        dataSource.onRefresh = { awaitCancellation() }

        assertEquals("last", provider.getModelName())
        assertEquals(ModelNameProvider.REFRESH_TIMEOUT_MS, currentTime)
    }

    @Test
    fun `uses the default when no name was ever fetched`() = runTest {
        dataSource.onRefresh = { throw IOException() }

        assertEquals(ModelNameProvider.DEFAULT_MODEL_NAME, provider.getModelName())
    }

    @Test
    fun `uses the default when the remote name is blank`() = runTest {
        dataSource.onRefresh = { dataSource.storedName = " " }

        assertEquals(ModelNameProvider.DEFAULT_MODEL_NAME, provider.getModelName())
    }

    @Test
    fun `stops when the caller is cancelled`() = runTest {
        dataSource.onRefresh = { throw CancellationException() }

        val result = runCatching { provider.getModelName() }

        assertTrue(result.exceptionOrNull() is CancellationException)
    }
}

private class FakeModelNameDataSource : ModelNameDataSource {
    var storedName = ""
    var onRefresh: suspend () -> Unit = {}

    override suspend fun refresh() = onRefresh()

    override fun getLastFetchedName(): String = storedName
}

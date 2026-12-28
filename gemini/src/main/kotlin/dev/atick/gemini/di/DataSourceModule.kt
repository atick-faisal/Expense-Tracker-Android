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

package dev.atick.gemini.di

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dev.atick.gemini.data.GeminiDataSource
import dev.atick.gemini.data.GeminiDataSourceImpl
import dev.atick.gemini.data.ModelNameDataSource
import dev.atick.gemini.data.ModelNameDataSourceImpl
import javax.inject.Singleton

/**
 * Dagger module that provides the bindings for the [GeminiDataSource] and [ModelNameDataSource]
 * interfaces.
 */
@Module
@InstallIn(SingletonComponent::class)
abstract class DataSourceModule {
    /**
     * Binds the [GeminiDataSourceImpl] implementation to the [GeminiDataSource] interface.
     *
     * @param dataSource The implementation of [GeminiDataSource] to be bound.
     * @return The [GeminiDataSource] interface.
     */
    @Binds
    @Singleton
    abstract fun bindGeminiDataSource(dataSource: GeminiDataSourceImpl): GeminiDataSource

    /**
     * Binds the [ModelNameDataSourceImpl] implementation to the [ModelNameDataSource] interface.
     *
     * @param dataSource The implementation of [ModelNameDataSource] to be bound.
     * @return The [ModelNameDataSource] interface.
     */
    @Binds
    @Singleton
    abstract fun bindModelNameDataSource(dataSource: ModelNameDataSourceImpl): ModelNameDataSource
}

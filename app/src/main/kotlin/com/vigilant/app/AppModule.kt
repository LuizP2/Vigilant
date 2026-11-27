package com.vigilant.app

import com.vigilant.core.update.UpdateConfig
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
object AppModule {
    @Provides fun updateConfig() = UpdateConfig(repository = BuildConfig.UPDATE_REPO)
}

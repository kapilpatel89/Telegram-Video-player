package com.kaps.telegramvideo.di

import com.kaps.telegramvideo.data.repository.VideoRepositoryImpl
import com.kaps.telegramvideo.domain.repository.VideoRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    @Singleton
    abstract fun bindVideoRepository(
        videoRepositoryImpl: VideoRepositoryImpl
    ): VideoRepository

    @Binds
    @Singleton
    abstract fun bindSourceRepository(
        sourceRepositoryImpl: com.kaps.telegramvideo.data.repository.SourceRepositoryImpl
    ): com.kaps.telegramvideo.domain.repository.SourceRepository
}

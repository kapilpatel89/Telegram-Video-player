package com.kaps.telegramvideo.di

import android.content.Context
import coil.ImageLoader
import coil.util.DebugLogger
import com.kaps.telegramvideo.data.remote.TelegramThumbnailFetcher
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object CoilModule {

    @Provides
    @Singleton
    fun provideImageLoader(
        @ApplicationContext context: Context,
        thumbnailFetcherFactory: TelegramThumbnailFetcher.Factory
    ): ImageLoader {
        return ImageLoader.Builder(context)
            .components {
                add(thumbnailFetcherFactory)
            }
            .logger(DebugLogger())
            .build()
    }
}

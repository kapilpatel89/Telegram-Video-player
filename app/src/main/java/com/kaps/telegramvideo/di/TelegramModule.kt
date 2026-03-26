package com.kaps.telegramvideo.di

import android.content.Context
import com.kaps.telegramvideo.data.remote.MessageSource
import com.kaps.telegramvideo.data.remote.TelegramClient
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object TelegramModule {

    @Provides
    @Singleton
    fun provideTelegramClient(@ApplicationContext context: Context): TelegramClient {
        return TelegramClient(context)
    }

    @Provides
    @Singleton
    fun provideMessageSource(client: TelegramClient): MessageSource {
        return MessageSource(client)
    }

    @Provides
    @Singleton
    fun provideStreamProxyServer(client: TelegramClient): com.kaps.telegramvideo.data.remote.StreamProxyServer {
        return com.kaps.telegramvideo.data.remote.StreamProxyServer(client)
    }
}

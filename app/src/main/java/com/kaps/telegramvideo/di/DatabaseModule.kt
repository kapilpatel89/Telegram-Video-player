package com.kaps.telegramvideo.di

import android.content.Context
import androidx.room.Room
import com.kaps.telegramvideo.data.local.AppDatabase
import com.kaps.telegramvideo.data.local.dao.VideoDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): AppDatabase {
        return Room.databaseBuilder(
            context,
            AppDatabase::class.java,
            "telegram_video_db"
        )
        .fallbackToDestructiveMigration()
        .build()
    }

    @Provides
    fun provideVideoDao(db: AppDatabase): VideoDao {
        return db.videoDao()
    }

    @Provides
    fun provideSourceDao(db: AppDatabase): com.kaps.telegramvideo.data.local.dao.SourceDao {
        return db.sourceDao()
    }
}

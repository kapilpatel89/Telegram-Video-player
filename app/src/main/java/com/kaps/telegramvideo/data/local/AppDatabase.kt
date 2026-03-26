package com.kaps.telegramvideo.data.local

import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import android.content.Context
import com.kaps.telegramvideo.data.local.dao.SourceDao
import com.kaps.telegramvideo.data.local.dao.VideoDao
import com.kaps.telegramvideo.data.local.entity.SourceEntity
import com.kaps.telegramvideo.data.local.entity.VideoEntity

@Database(
    entities = [VideoEntity::class, SourceEntity::class],
    version = 2,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun videoDao(): VideoDao
    abstract fun sourceDao(): SourceDao
}

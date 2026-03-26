package com.kaps.telegramvideo.data.local.dao

import androidx.room.*
import com.kaps.telegramvideo.data.local.entity.VideoEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface VideoDao {
    @Query("SELECT * FROM videos WHERE chatId = :chatId ORDER BY dateUnix DESC")
    fun observeAll(chatId: Long): Flow<List<VideoEntity>>

    @Query("SELECT * FROM videos WHERE chatId = :chatId AND caption LIKE '%' || :query || '%'")
    fun search(chatId: Long, query: String): Flow<List<VideoEntity>>
    
    @Query("SELECT * FROM videos ORDER BY dateUnix DESC")
    fun observeAllFeed(): Flow<List<VideoEntity>>

    @Query("SELECT * FROM videos WHERE caption LIKE '%' || :query || '%' ORDER BY dateUnix DESC")
    fun searchAllFeed(query: String): Flow<List<VideoEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(videos: List<VideoEntity>)

    @Query("UPDATE videos SET localFilePath = :path, isCached = 1 WHERE fileId = :fileId")
    suspend fun markCached(fileId: Int, path: String)

    @Query("DELETE FROM videos WHERE chatId = :chatId")
    suspend fun clearAll(chatId: Long)
    
    @Query("DELETE FROM videos")
    suspend fun clearAllCache()

    @Query("SELECT MIN(messageId) FROM videos WHERE chatId = :chatId")
    suspend fun getOldestMessageId(chatId: Long): Long?

    @Query("SELECT * FROM videos WHERE fileId = :fileId LIMIT 1")
    suspend fun getByFileId(fileId: Int): com.kaps.telegramvideo.data.local.entity.VideoEntity?
}

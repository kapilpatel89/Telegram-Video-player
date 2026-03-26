package com.kaps.telegramvideo.data.local.dao

import androidx.room.*
import com.kaps.telegramvideo.data.local.entity.SourceEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface SourceDao {
    @Query("SELECT * FROM sources ORDER BY addedAt DESC")
    fun observeAll(): Flow<List<SourceEntity>>

    @Query("SELECT * FROM sources WHERE chatId = :chatId LIMIT 1")
    suspend fun getByChatId(chatId: Long): SourceEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(source: SourceEntity)

    @Delete
    suspend fun delete(source: SourceEntity)

    @Query("DELETE FROM sources WHERE chatId = :chatId")
    suspend fun deleteByChatId(chatId: Long)

    @Query("SELECT COUNT(*) FROM sources")
    suspend fun count(): Int
}

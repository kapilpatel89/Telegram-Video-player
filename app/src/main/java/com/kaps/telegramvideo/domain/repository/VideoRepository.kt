package com.kaps.telegramvideo.domain.repository

import com.kaps.telegramvideo.domain.model.VideoItem
import kotlinx.coroutines.flow.Flow

interface VideoRepository {
    fun observeVideos(chatId: Long): Flow<List<VideoItem>>
    fun searchVideos(chatId: Long, query: String): Flow<List<VideoItem>>
    
    fun observeAllFeed(): Flow<List<VideoItem>>
    fun searchAllFeed(query: String): Flow<List<VideoItem>>
    
    suspend fun fetchAndCacheVideos(chatId: Long, fromMessageId: Long = 0L): Result<Int>
    suspend fun fetchMoreForSources(sourceIds: List<Long>): Result<Int>
    
    suspend fun getStreamableUri(fileId: Int): Result<String>
    suspend fun getVideo(fileId: Int): Result<VideoItem>
    suspend fun clearCache(chatId: Long)
    suspend fun clearAllCache()
}

package com.kaps.telegramvideo.data.repository

import com.kaps.telegramvideo.data.local.dao.VideoDao
import com.kaps.telegramvideo.data.remote.MessageSource
import com.kaps.telegramvideo.domain.model.VideoItem
import com.kaps.telegramvideo.domain.model.toDomain
import com.kaps.telegramvideo.domain.model.toEntity
import com.kaps.telegramvideo.domain.repository.VideoRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class VideoRepositoryImpl @Inject constructor(
    private val messageSource: MessageSource,
    private val videoDao: VideoDao
) : VideoRepository {

    override fun observeVideos(chatId: Long): Flow<List<VideoItem>> {
        return videoDao.observeAll(chatId).map { entities ->
            entities.map { it.toDomain() }
        }
    }

    override fun searchVideos(chatId: Long, query: String): Flow<List<VideoItem>> {
        return videoDao.search(chatId, query).map { entities ->
            entities.map { it.toDomain() }
        }
    }

    override fun observeAllFeed(): Flow<List<VideoItem>> {
        return videoDao.observeAllFeed().map { entities ->
            entities.map { it.toDomain() }
        }
    }

    override fun searchAllFeed(query: String): Flow<List<VideoItem>> {
        return videoDao.searchAllFeed(query).map { entities ->
            entities.map { it.toDomain() }
        }
    }

    override suspend fun fetchAndCacheVideos(chatId: Long, fromMessageId: Long): Result<Int> {
        return try {
            val messages = messageSource.getMessages(chatId, fromMessageId)
            val videoEntities = messages.mapNotNull { it.toEntity(chatId) }
            videoDao.insertAll(videoEntities)
            Result.success(videoEntities.size)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun fetchMoreForSources(sourceIds: List<Long>): Result<Int> {
        return try {
            var totalFetched = 0
            for (chatId in sourceIds) {
                // Get the oldest message ID we have for this chat so we can fetch older ones
                val oldestId = videoDao.getOldestMessageId(chatId) ?: 0L
                val messages = messageSource.getMessages(chatId, oldestId)
                val videoEntities = messages.mapNotNull { it.toEntity(chatId) }
                videoDao.insertAll(videoEntities)
                totalFetched += videoEntities.size
            }
            Result.success(totalFetched)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun getStreamableUri(fileId: Int): Result<String> {
        // Return a custom URI that our DataSource.Factory will recognize
        return Result.success("tgstream://$fileId")
    }

    override suspend fun getVideo(fileId: Int): Result<VideoItem> {
        return try {
            val entity = videoDao.getByFileId(fileId) ?: throw Exception("Video not found")
            Result.success(entity.toDomain())
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun clearCache(chatId: Long) {
        videoDao.clearAll(chatId)
    }

    override suspend fun clearAllCache() {
        videoDao.clearAllCache()
    }
}

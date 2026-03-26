package com.kaps.telegramvideo.domain.repository

import com.kaps.telegramvideo.domain.model.SourceItem
import kotlinx.coroutines.flow.Flow

interface SourceRepository {
    fun observeSources(): Flow<List<SourceItem>>
    suspend fun resolveAndAddSource(linkOrId: String): Result<SourceItem>
    suspend fun removeSource(chatId: Long)
    suspend fun getSourceCount(): Int
}

package com.kaps.telegramvideo.data.remote

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.drinkless.tdlib.TdApi
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class MessageSource @Inject constructor(
    private val client: TelegramClient
) {

    suspend fun getMessages(
        chatId: Long,
        fromMessageId: Long = 0,
        limit: Int = 50
    ): List<TdApi.Message> {
        val result = client.send(TdApi.GetChatHistory(chatId, fromMessageId, 0, limit, false))
        return result.messages.toList()
    }

    suspend fun downloadFilePart(
        fileId: Int,
        priority: Int = 32
    ): Flow<TdApi.File> {
        // Start download
        client.send(TdApi.DownloadFile(fileId, priority, 0, 0, true))
        
        // Return a flow of file updates
        return client.updates
            .filterIsInstance<TdApi.UpdateFile>()
            .filter { it.file.id == fileId }
            .map { it.file }
    }

    suspend fun getThumbnailBytes(thumbnail: TdApi.Thumbnail): ByteArray? {
        val file = thumbnail.file
        if (file.local.isDownloadingCompleted) {
            return File(file.local.path).readBytes()
        }

        // Wait for download
        client.send(TdApi.DownloadFile(file.id, 1, 0, 0, true))
        
        val downloadedFile = client.updates
            .filterIsInstance<TdApi.UpdateFile>()
            .filter { it.file.id == file.id }
            .filter { it.file.local.isDownloadingCompleted }
            .first()
            .file
            
        return if (downloadedFile.local.isDownloadingCompleted) {
            File(downloadedFile.local.path).readBytes()
        } else null
    }
}

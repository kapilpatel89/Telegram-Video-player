package com.kaps.telegramvideo.data.repository

import com.kaps.telegramvideo.data.local.dao.SourceDao
import com.kaps.telegramvideo.data.local.dao.VideoDao
import com.kaps.telegramvideo.data.local.entity.SourceEntity
import com.kaps.telegramvideo.data.remote.TelegramClient
import com.kaps.telegramvideo.domain.model.SourceItem
import com.kaps.telegramvideo.domain.model.toDomain
import com.kaps.telegramvideo.domain.repository.SourceRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.drinkless.tdlib.TdApi
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SourceRepositoryImpl @Inject constructor(
    private val sourceDao: SourceDao,
    private val videoDao: VideoDao,
    private val client: TelegramClient
) : SourceRepository {

    override fun observeSources(): Flow<List<SourceItem>> {
        return sourceDao.observeAll().map { list -> list.map { it.toDomain() } }
    }

    override suspend fun getSourceCount(): Int {
        return sourceDao.count()
    }

    override suspend fun removeSource(chatId: Long) {
        sourceDao.deleteByChatId(chatId)
        videoDao.clearAll(chatId) // Optional: Clear cached videos for this source
    }

    override suspend fun resolveAndAddSource(linkOrId: String): Result<SourceItem> {
        return try {
            val chatId = resolveChatIdViaTdlib(linkOrId)
            
            // Fetch chat details
            val chat = client.send(TdApi.GetChat(chatId))
            var typeStr = "unknown"
            var memberCount = 0
            var username: String? = null
            
            when (val type = chat.type) {
                is TdApi.ChatTypeSupergroup -> {
                    typeStr = if (type.isChannel) "channel" else "group"
                    val supergroup = client.send(TdApi.GetSupergroup(type.supergroupId))
                    memberCount = supergroup.memberCount
                    username = supergroup.usernames?.activeUsernames?.firstOrNull()
                }
                is TdApi.ChatTypeBasicGroup -> {
                    typeStr = "group"
                    val group = client.send(TdApi.GetBasicGroup(type.basicGroupId))
                    memberCount = group.memberCount
                }
                is TdApi.ChatTypePrivate -> {
                    typeStr = "bot" // or user, but we assume bot for video sources
                    val user = client.send(TdApi.GetUser(type.userId))
                    username = user.usernames?.activeUsernames?.firstOrNull()
                }
            }
            
            // Optionally try to download the small photo for cache
            var localPhotoPath: String? = null
            chat.photo?.small?.id?.let { fileId ->
                try {
                    val fileInfo = client.send(TdApi.DownloadFile(fileId, 1, 0, 0, false))
                    if (fileInfo.local?.isDownloadingCompleted == true) {
                        localPhotoPath = fileInfo.local?.path
                    }
                } catch (e: Exception) {
                    // Ignore photo failure
                }
            }

            val entity = SourceEntity(
                chatId = chat.id,
                title = chat.title,
                username = username,
                photoPath = localPhotoPath ?: chat.photo?.small?.local?.path,
                type = typeStr,
                memberCount = memberCount
            )
            
            sourceDao.insert(entity)
            Result.success(entity.toDomain())
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private suspend fun resolveChatIdViaTdlib(input: String): Long {
        val trimmed = input.trim()
        
        // Is it already a numeric ID?
        trimmed.toLongOrNull()?.let { return it }

        // Is it a username? (e.g. @channelname or channelname)
        var username = trimmed
        if (username.startsWith("https://t.me/")) {
            val parts = username.substringAfter("t.me/").split("/")
            if (parts.isNotEmpty()) {
                username = parts[0]
            }
        }
        username = username.removePrefix("@")
        
        // Search public chat
        val chat = client.send(TdApi.SearchPublicChat(username))
        return chat.id
    }
}

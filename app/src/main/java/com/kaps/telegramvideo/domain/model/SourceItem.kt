package com.kaps.telegramvideo.domain.model

import androidx.compose.runtime.Immutable
import com.kaps.telegramvideo.data.local.entity.SourceEntity

@Immutable
data class SourceItem(
    val id: Int,
    val chatId: Long,
    val title: String,
    val username: String?,
    val photoPath: String?,
    val type: String, // "channel", "group", "bot"
    val memberCount: Int
)

fun SourceEntity.toDomain() = SourceItem(
    id = id,
    chatId = chatId,
    title = title,
    username = username,
    photoPath = photoPath,
    type = type,
    memberCount = memberCount
)

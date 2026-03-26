package com.kaps.telegramvideo.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "sources")
data class SourceEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val chatId: Long,          // Resolved TDLib chat ID (negative for channels/groups)
    val title: String,         // Display name fetched from Telegram
    val username: String?,     // @username if available
    val photoPath: String?,    // Local path to chat photo thumbnail
    val type: String,          // "channel", "group", "bot"
    val memberCount: Int = 0,
    val addedAt: Long = System.currentTimeMillis()
)

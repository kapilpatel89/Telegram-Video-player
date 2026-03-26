package com.kaps.telegramvideo.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "videos")
data class VideoEntity(
    @PrimaryKey val messageId: Long,
    val chatId: Long,
    val fileId: Int,
    val thumbnailFileId: Int?,
    val caption: String,
    val durationSeconds: Int,
    val fileSizeBytes: Long,
    val width: Int,
    val height: Int,
    val dateUnix: Int,
    val mimeType: String,
    val localFilePath: String?,
    val isCached: Boolean = false
)

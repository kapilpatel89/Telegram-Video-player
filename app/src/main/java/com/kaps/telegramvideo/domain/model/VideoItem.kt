package com.kaps.telegramvideo.domain.model

import androidx.compose.runtime.Immutable
import com.kaps.telegramvideo.data.local.entity.VideoEntity
import org.drinkless.tdlib.TdApi

@Immutable
data class VideoItem(
    val messageId: Long,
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
    val localFilePath: String?
)

fun VideoEntity.toDomain(): VideoItem = VideoItem(
    messageId = messageId,
    chatId = chatId,
    fileId = fileId,
    thumbnailFileId = thumbnailFileId,
    caption = caption,
    durationSeconds = durationSeconds,
    fileSizeBytes = fileSizeBytes,
    width = width,
    height = height,
    dateUnix = dateUnix,
    mimeType = mimeType,
    localFilePath = localFilePath
)

fun TdApi.Message.toEntity(chatId: Long): VideoEntity? {
    val videoContent = content as? TdApi.MessageVideo ?: return null
    val video = videoContent.video
    
    return VideoEntity(
        messageId = id,
        chatId = chatId,
        fileId = video.video.id,
        thumbnailFileId = video.thumbnail?.file?.id,
        caption = videoContent.caption?.text ?: "",
        durationSeconds = video.duration,
        fileSizeBytes = video.video.expectedSize,
        width = video.width,
        height = video.height,
        dateUnix = date,
        mimeType = video.mimeType,
        localFilePath = video.video.local.path,
        isCached = video.video.local.isDownloadingCompleted
    )
}

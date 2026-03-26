package com.kaps.telegramvideo.data.remote

import android.content.Context
import coil.ImageLoader
import coil.decode.DataSource
import coil.fetch.FetchResult
import coil.fetch.Fetcher
import coil.fetch.SourceResult
import coil.request.Options
import okio.Buffer
import org.drinkless.tdlib.TdApi
import javax.inject.Inject
import javax.inject.Singleton
import java.io.File

class TelegramThumbnailFetcher(
    private val fileId: Int, // The fileId of the thumbnail
    private val context: Context,
    private val messageSource: MessageSource
) : Fetcher {

    override suspend fun fetch(): FetchResult? {
        // TdApi.Thumbnail doesn't have its own fileId, but its file has one.
        // The fileId passed here should be the thumbnail.file.id
        
        val thumbnail = TdApi.Thumbnail().apply {
            file = TdApi.File().apply { id = fileId }
        }
        
        val bytes = messageSource.getThumbnailBytes(thumbnail) ?: return null
        
        return SourceResult(
            source = coil.decode.ImageSource(
                source = Buffer().write(bytes),
                context = context
            ),
            mimeType = "image/jpeg",
            dataSource = DataSource.DISK
        )
    }

    @Singleton
    class Factory @Inject constructor(
        private val messageSource: MessageSource
    ) : Fetcher.Factory<Int> {
        override fun create(data: Int, options: Options, imageLoader: ImageLoader): Fetcher {
            return TelegramThumbnailFetcher(data, options.context, messageSource)
        }
    }
}

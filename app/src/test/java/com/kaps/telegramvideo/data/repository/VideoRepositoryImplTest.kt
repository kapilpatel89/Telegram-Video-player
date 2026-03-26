package com.kaps.telegramvideo.data.repository

import com.kaps.telegramvideo.data.local.dao.VideoDao
import com.kaps.telegramvideo.data.remote.MessageSource
import com.kaps.telegramvideo.domain.model.VideoItem
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.drinkless.tdlib.TdApi
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.mockito.Mock
import org.mockito.Mockito.`when`
import org.mockito.MockitoAnnotations

@OptIn(ExperimentalCoroutinesApi::class)
class VideoRepositoryImplTest {

    @Mock
    private lateinit var messageSource: MessageSource
    
    @Mock
    private lateinit var videoDao: VideoDao
    
    private lateinit var repository: VideoRepositoryImpl

    @Before
    fun setup() {
        MockitoAnnotations.openMocks(this)
        repository = VideoRepositoryImpl(messageSource, videoDao)
    }

    @Test
    fun `observeVideos maps entities to domain objects`() = runTest {
        val chatId = 123L
        val entities = emptyList<com.kaps.telegramvideo.data.local.entity.VideoEntity>()
        `when`(videoDao.observeAll(chatId)).thenReturn(flowOf(entities))
        
        repository.observeVideos(chatId).collect { videos ->
            assertEquals(0, videos.size)
        }
    }

    @Test
    fun `fetchAndCacheVideos returns success on valid messages`() = runTest {
        val chatId = 123L
        val messages = listOf(
            TdApi.Message().apply { 
                id = 1
                date = 1000
                content = TdApi.MessageVideo().apply {
                    video = TdApi.Video().apply {
                        video = TdApi.File().apply { id = 101; expectedSize = 1000 }
                        duration = 60
                        width = 1920
                        height = 1080
                        mimeType = "video/mp4"
                    }
                    caption = TdApi.FormattedText().apply { text = "Nature" }
                }
            }
        )
        
        `when`(messageSource.getMessages(chatId, 0L)).thenReturn(messages)
        
        val result = repository.fetchAndCacheVideos(chatId, 0L)
        
        assertEquals(true, result.isSuccess)
        assertEquals(1, result.getOrNull())
    }
}

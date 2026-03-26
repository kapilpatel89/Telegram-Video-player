package com.kaps.telegramvideo.presentation.feed

import com.kaps.telegramvideo.domain.model.VideoItem
import com.kaps.telegramvideo.domain.repository.VideoRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.*
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.mockito.Mock
import org.mockito.Mockito.`when`
import org.mockito.MockitoAnnotations
import app.cash.turbine.test

@OptIn(ExperimentalCoroutinesApi::class)
class FeedViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    @Mock
    private lateinit var videoRepository: VideoRepository
    
    private lateinit var viewModel: FeedViewModel

    @Before
    fun setup() {
        MockitoAnnotations.openMocks(this)
        Dispatchers.setMain(testDispatcher)
        
        `when`(videoRepository.observeVideos(0L)).thenReturn(flowOf(emptyList()))
        
        viewModel = FeedViewModel(videoRepository)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `initial state is loading and then success`() = runTest {
        val videos = listOf(
            VideoItem(1, 0, 101, null, "Test", 60, 1000, 1920, 1080, 12345, "video/mp4", null)
        )
        `when`(videoRepository.observeVideos(0L)).thenReturn(flowOf(videos))
        
        viewModel.uiState.test {
            val initialState = awaitItem()
            assertEquals(true, initialState.isLoadingMore) // loadMore called in init
            
            val updatedState = awaitItem()
            assertEquals(videos, updatedState.videos)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `search query changes update state after debounce`() = runTest {
        viewModel.onSearchQueryChange("nature")
        testDispatcher.scheduler.advanceTimeBy(350)
        
        assertEquals("nature", viewModel.uiState.value.searchQuery)
    }
}

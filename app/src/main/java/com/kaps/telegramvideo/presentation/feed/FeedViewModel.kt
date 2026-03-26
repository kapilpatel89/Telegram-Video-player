package com.kaps.telegramvideo.presentation.feed

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kaps.telegramvideo.domain.model.SourceItem
import com.kaps.telegramvideo.domain.repository.SourceRepository
import com.kaps.telegramvideo.domain.repository.VideoRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class FeedViewModel @Inject constructor(
    private val videoRepository: VideoRepository,
    private val sourceRepository: SourceRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(FeedUiState())
    val uiState: StateFlow<FeedUiState> = _uiState.asStateFlow()

    private var searchJob: Job? = null
    private var observeJob: Job? = null
    
    private val installedSources = MutableStateFlow<List<SourceItem>>(emptyList())

    init {
        viewModelScope.launch {
            sourceRepository.observeSources().collect { sources ->
                installedSources.value = sources
                _uiState.update { it.copy(hasSources = sources.isNotEmpty()) }
                if (sources.isNotEmpty()) {
                    loadMore() // Fetch missing videos if any
                }
            }
        }
        observeVideos()
    }

    private fun observeVideos() {
        observeJob?.cancel()
        observeJob = viewModelScope.launch {
            videoRepository.observeAllFeed()
                .collect { videos ->
                    _uiState.update { it.copy(videos = videos) }
                }
        }
    }

    fun loadMore() {
        val currentState = _uiState.value
        if (currentState.isLoadingMore || currentState.endReached || installedSources.value.isEmpty()) return

        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingMore = true) }
            
            val sourceIds = installedSources.value.map { it.chatId }
            val result = videoRepository.fetchMoreForSources(sourceIds)
            
            result.onSuccess { count ->
                _uiState.update { it.copy(
                    isLoadingMore = false,
                    endReached = count == 0
                ) }
            }.onFailure { e ->
                _uiState.update { it.copy(
                    isLoadingMore = false,
                    error = e.message ?: "Failed to load more"
                ) }
            }
        }
    }

    fun onSearchQueryChange(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
        
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            delay(300)
            if (query.isBlank()) {
                observeVideos()
            } else {
                observeJob?.cancel()
                videoRepository.searchAllFeed(query)
                    .collect { videos ->
                        _uiState.update { it.copy(videos = videos) }
                    }
            }
        }
    }

    fun refreshFeed() {
        if (_uiState.value.isRefreshing) return
        viewModelScope.launch {
            _uiState.update { it.copy(isRefreshing = true, endReached = false) }
            // Clear cached videos
            videoRepository.clearAllCache()
            // Re-fetch from latest (messageId = 0 means "start from newest")
            val sourceIds = installedSources.value.map { it.chatId }
            for (chatId in sourceIds) {
                videoRepository.fetchAndCacheVideos(chatId, fromMessageId = 0L)
            }
            // Re-observe DB so grid updates
            observeVideos()
            _uiState.update { it.copy(isRefreshing = false) }
        }
    }
}

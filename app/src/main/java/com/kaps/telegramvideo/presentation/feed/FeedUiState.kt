package com.kaps.telegramvideo.presentation.feed

import com.kaps.telegramvideo.domain.model.VideoItem

data class FeedUiState(
    val isLoading: Boolean = false,
    val isRefreshing: Boolean = false,
    val isLoadingMore: Boolean = false,
    val endReached: Boolean = false,
    val hasSources: Boolean = true,
    val error: String? = null,
    val videos: List<VideoItem> = emptyList(),
    val searchQuery: String = ""
)

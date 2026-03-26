package com.kaps.telegramvideo.presentation.player

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kaps.telegramvideo.domain.repository.VideoRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed class PlayerState {
    object Loading : PlayerState()
    data class Ready(val uri: String, val mimeType: String? = null) : PlayerState()
    data class Error(val message: String) : PlayerState()
}

@HiltViewModel
class PlayerViewModel @Inject constructor(
    private val videoRepository: VideoRepository,
    private val proxyServer: com.kaps.telegramvideo.data.remote.StreamProxyServer,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val fileId: Int = checkNotNull(savedStateHandle["fileId"])
    private val _playerState = MutableStateFlow<PlayerState>(PlayerState.Loading)
    val playerState: StateFlow<PlayerState> = _playerState.asStateFlow()

    val proxyStats = proxyServer.stats
    var videoTitle by mutableStateOf("Loading...")

    init {
        proxyServer.start()
        loadVideo()
    }

    private fun loadVideo() {
        viewModelScope.launch {
            _playerState.value = PlayerState.Loading
            videoTitle = "Loading..."
            proxyServer.resetStats()
            
            // Get original filename/title and generate proxy URL
            videoRepository.getVideo(fileId).onSuccess { video ->
                videoTitle = video.caption.takeIf { it.isNotBlank() } ?: "Video Stream"
                val streamUrl = proxyServer.getStreamUrl(fileId, video.mimeType)
                _playerState.value = PlayerState.Ready(streamUrl, video.mimeType)
            }.onFailure {
                videoTitle = "Video Stream"
                val streamUrl = proxyServer.getStreamUrl(fileId)
                _playerState.value = PlayerState.Ready(streamUrl)
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        proxyServer.resetStats()
    }
}

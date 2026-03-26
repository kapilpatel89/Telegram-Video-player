package com.kaps.telegramvideo.presentation.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kaps.telegramvideo.data.remote.TelegramClient
import com.kaps.telegramvideo.domain.model.SourceItem
import com.kaps.telegramvideo.domain.repository.SourceRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SettingsUiState(
    val sources: List<SourceItem> = emptyList(),
    val isResolving: Boolean = false,
    val resolveError: String? = null,
    val isClearingCache: Boolean = false,
    val isLoggingOut: Boolean = false
)

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val sourceRepository: SourceRepository,
    private val telegramClient: TelegramClient
) : ViewModel() {

    private val _uiState = MutableStateFlow(SettingsUiState())
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            sourceRepository.observeSources().collect { sources ->
                _uiState.update { it.copy(sources = sources) }
            }
        }
    }

    fun addSource(linkOrId: String) {
        if (linkOrId.isBlank()) return
        
        viewModelScope.launch {
            _uiState.update { it.copy(isResolving = true, resolveError = null) }
            
            val result = sourceRepository.resolveAndAddSource(linkOrId)
            
            _uiState.update { it.copy(
                isResolving = false,
                resolveError = result.exceptionOrNull()?.message
            )}
        }
    }

    fun removeSource(chatId: Long) {
        viewModelScope.launch {
            sourceRepository.removeSource(chatId)
        }
    }

    fun logout() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoggingOut = true) }
            telegramClient.logOut()
            // State will update via AuthState flow in MainActivity/Client
        }
    }
}

package com.kaps.telegramvideo.presentation.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kaps.telegramvideo.data.remote.TelegramClient
import com.kaps.telegramvideo.data.remote.TelegramException
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.drinkless.tdlib.TdApi
import javax.inject.Inject

@HiltViewModel
class AuthViewModel @Inject constructor(
    private val client: TelegramClient
) : ViewModel() {

    private val _uiState = MutableStateFlow<AuthUiState>(AuthUiState.Idle)
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            client.authState.collect { state ->
                when (state) {
                    is TdApi.AuthorizationStateWaitPhoneNumber -> _uiState.value = AuthUiState.Idle
                    is TdApi.AuthorizationStateWaitCode -> _uiState.value = AuthUiState.WaitingForCode
                    is TdApi.AuthorizationStateWaitPassword -> _uiState.value = AuthUiState.WaitingForPassword
                    is TdApi.AuthorizationStateReady -> _uiState.value = AuthUiState.Authenticated
                    is TdApi.AuthorizationStateLoggingOut,
                    is TdApi.AuthorizationStateClosing,
                    is TdApi.AuthorizationStateClosed -> _uiState.value = AuthUiState.Idle
                    null -> _uiState.value = AuthUiState.Idle
                }
            }
        }
    }

    fun submitPhoneNumber(phone: String) {
        viewModelScope.launch {
            _uiState.value = AuthUiState.Loading
            try {
                client.setPhoneNumber(phone)
            } catch (e: TelegramException) {
                _uiState.value = AuthUiState.Error(e.message ?: "Failed to send code")
            } catch (e: Exception) {
                _uiState.value = AuthUiState.Error("An error occurred")
            }
        }
    }

    fun submitOtp(code: String) {
        viewModelScope.launch {
            _uiState.value = AuthUiState.Loading
            try {
                client.submitOtp(code)
            } catch (e: TelegramException) {
                _uiState.value = AuthUiState.Error(e.message ?: "Invalid code")
            } catch (e: Exception) {
                _uiState.value = AuthUiState.Error("An error occurred")
            }
        }
    }

    fun submitPassword(password: String) {
        viewModelScope.launch {
            _uiState.value = AuthUiState.Loading
            try {
                client.checkPassword(password)
            } catch (e: TelegramException) {
                _uiState.value = AuthUiState.Error(e.message ?: "Incorrect password")
            } catch (e: Exception) {
                _uiState.value = AuthUiState.Error("An error occurred")
            }
        }
    }

    fun resetError() {
        _uiState.value = AuthUiState.Idle
    }
}

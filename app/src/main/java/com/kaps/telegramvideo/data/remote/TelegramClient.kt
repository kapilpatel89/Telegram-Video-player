package com.kaps.telegramvideo.data.remote

import android.content.Context
import android.util.Log
import com.kaps.telegramvideo.BuildConfig
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import org.drinkless.tdlib.Client
import org.drinkless.tdlib.TdApi
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

@Singleton
class TelegramClient @Inject constructor(
    @ApplicationContext private val context: Context
) {

    private val _updates = MutableSharedFlow<TdApi.Object>(extraBufferCapacity = 100)
    val updates = _updates.asSharedFlow()

    private val _authState = MutableStateFlow<TdApi.AuthorizationState?>(null)
    val authState: StateFlow<TdApi.AuthorizationState?> = _authState.asStateFlow()

    private var client: Client? = null
    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())

    private val tag = "TelegramClient"

    init {
        initialize()
    }

    private fun initialize() {
        Log.d(tag, "Initializing TDLib Client...")
        try {
            // Set verbosity level statically if possible, otherwise via execute
            Client.execute(TdApi.SetLogVerbosityLevel(1))

            // create() takes an update handler callback. Handle Auth updates directly here to avoid race conditions.
            client = Client.create({ update ->
                if (update is TdApi.UpdateAuthorizationState) {
                    val authState = update.authorizationState
                    _authState.value = authState
                    Log.d(tag, "Auth state updated: ${authState::class.java.simpleName}")
                    
                    if (authState is TdApi.AuthorizationStateWaitTdlibParameters) {
                        // Launch in background scope
                        scope.launch {
                            setTdlibParameters()
                        }
                    }
                }
                
                // Also emit to the flow for other consumers
                scope.launch {
                    _updates.emit(update)
                }
            }, { error ->
                Log.e(tag, "Client error: ${error.message}")
            }, { fatalError ->
                Log.e(tag, "FATAL Client error: ${fatalError.message}")
            })
            
            Log.d(tag, "TDLib Client successfully created.")
        } catch (t: Throwable) {
            Log.e(tag, "CRITICAL: Initialization error: ${t.message}")
            t.printStackTrace()
        }
    }

    private suspend fun setTdlibParameters() {
        // Wait for client to be assigned if called too fast from callback
        while (client == null) {
            kotlinx.coroutines.delay(10)
        }
        
        Log.d(tag, "Setting TDLib Parameters (ID: ${BuildConfig.TELEGRAM_API_ID})...")
        
        val databaseDir = File(context.filesDir, "tdlib").absolutePath
        val parameters = TdApi.SetTdlibParameters().apply {
            databaseDirectory = databaseDir
            useMessageDatabase = true
            useChatInfoDatabase = true
            useFileDatabase = true
            useSecretChats = false
            apiId = BuildConfig.TELEGRAM_API_ID
            apiHash = BuildConfig.TELEGRAM_API_HASH
            systemLanguageCode = "en"
            deviceModel = android.os.Build.MODEL
            systemVersion = android.os.Build.VERSION.RELEASE
            applicationVersion = BuildConfig.VERSION_NAME
        }
        
        try {
            val result = send(parameters)
            Log.d(tag, "Parameters accepted: ${result::class.java.simpleName}")
        } catch (e: Exception) {
            Log.e(tag, "Failed to set TDLib parameters: ${e.message}")
        }
    }

    suspend fun <T : TdApi.Object> send(function: TdApi.Function<T>): T = withContext(Dispatchers.IO) {
        val currentClient = client ?: throw Exception("TDLib client not initialized. Library may be missing.")
        
        suspendCancellableCoroutine { continuation ->
            try {
                currentClient.send(function) { result ->
                    when (result) {
                        is TdApi.Error -> {
                            continuation.resumeWithException(TelegramException(result.code, result.message))
                        }
                        else -> {
                            @Suppress("UNCHECKED_CAST")
                            continuation.resume(result as T)
                        }
                    }
                }
            } catch (e: Exception) {
                continuation.resumeWithException(e)
            }
        }
    }

    // AUTH ACTIONS
    suspend fun setPhoneNumber(phone: String) {
        send(TdApi.SetAuthenticationPhoneNumber(phone, null))
    }

    suspend fun submitOtp(code: String) {
        send(TdApi.CheckAuthenticationCode(code))
    }

    suspend fun checkPassword(password: String) {
        send(TdApi.CheckAuthenticationPassword(password))
    }

    suspend fun logOut() {
        send(TdApi.LogOut())
    }
}

package com.kaps.telegramvideo

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.*
import androidx.navigation.compose.rememberNavController
import com.kaps.telegramvideo.data.remote.TelegramClient
import com.kaps.telegramvideo.presentation.navigation.NavGraph
import com.kaps.telegramvideo.presentation.navigation.Screen
import com.kaps.telegramvideo.presentation.theme.TelegramVideoTheme
import dagger.hilt.android.AndroidEntryPoint
import org.drinkless.tdlib.TdApi
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject
    lateinit var telegramClient: TelegramClient

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val authState by telegramClient.authState.collectAsState()
            
            // Determine start destination based on auth state
            val startDestination = remember(authState) {
                if (authState is TdApi.AuthorizationStateReady) {
                    Screen.Feed.route
                } else {
                    Screen.Phone.route
                }
            }

            TelegramVideoTheme {
                val navController = rememberNavController()
                NavGraph(navController = navController, startDestination = startDestination)
            }
        }
    }
}

package com.kaps.telegramvideo.presentation.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.NamedNavArgument
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.kaps.telegramvideo.presentation.auth.PhoneScreen
import com.kaps.telegramvideo.presentation.auth.OtpScreen
import com.kaps.telegramvideo.presentation.auth.PasswordScreen
import com.kaps.telegramvideo.presentation.feed.FeedScreen
import com.kaps.telegramvideo.presentation.player.PlayerScreen
import com.kaps.telegramvideo.presentation.settings.SettingsScreen

sealed class Screen(val route: String) {
    object Phone : Screen("auth/phone")
    object Otp : Screen("auth/otp")
    object Password : Screen("auth/password")
    object Feed : Screen("feed")
    object Player : Screen("player/{fileId}/{chatId}/{messageId}")
    object Settings : Screen("settings")
}

@Composable
fun NavGraph(
    navController: NavHostController,
    startDestination: String = Screen.Phone.route
) {
    NavHost(
        navController = navController,
        startDestination = startDestination
    ) {
        composable(Screen.Phone.route) {
            PhoneScreen(navController)
        }
        composable(Screen.Otp.route) {
            OtpScreen(navController)
        }
        composable(Screen.Password.route) {
            PasswordScreen(navController)
        }
        composable(Screen.Feed.route) {
            FeedScreen(navController)
        }
        composable(
            route = Screen.Player.route,
            arguments = listOf(
                navArgument("fileId") { type = NavType.IntType },
                navArgument("chatId") { type = NavType.LongType },
                navArgument("messageId") { type = NavType.LongType }
            )
        ) {
            PlayerScreen(navController)
        }
        composable(Screen.Settings.route) {
            SettingsScreen(navController)
        }
    }
}

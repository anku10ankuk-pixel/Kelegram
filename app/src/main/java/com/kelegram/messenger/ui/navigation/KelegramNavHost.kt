package com.kelegram.messenger.ui.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.kelegram.messenger.ui.screens.about.AboutScreen
import com.kelegram.messenger.ui.screens.chat.ChatScreen
import com.kelegram.messenger.ui.screens.home.HomeScreen
import com.kelegram.messenger.ui.screens.login.LoginScreen
import com.kelegram.messenger.ui.screens.newchat.NewChatScreen
import com.kelegram.messenger.ui.screens.personas.PersonasScreen
import com.kelegram.messenger.ui.screens.profile.EditProfileScreen
import com.kelegram.messenger.ui.screens.settings.SettingsScreen

@Composable
fun KelegramNavHost(startDestination: String) {
    val navController = rememberNavController()

    NavHost(navController = navController, startDestination = startDestination) {
        composable(Routes.LOGIN) {
            LoginScreen(
                onCompleted = {
                    navController.navigate(Routes.HOME) {
                        popUpTo(Routes.LOGIN) { inclusive = true }
                    }
                },
            )
        }
        composable(Routes.HOME) {
            HomeScreen(
                onOpenChat = { chatId -> navController.navigate(Routes.chat(chatId)) },
                onNewChat = { isChannel -> navController.navigate(Routes.newChat(isChannel)) },
                onOpenPersonas = { navController.navigate(Routes.PERSONAS) },
                onOpenSettings = { navController.navigate(Routes.SETTINGS) },
                onOpenAbout = { navController.navigate(Routes.ABOUT) },
            )
        }
        composable(
            route = Routes.CHAT,
            arguments = listOf(navArgument("chatId") { type = NavType.LongType }),
        ) { entry ->
            ChatScreen(
                chatId = entry.arguments?.getLong("chatId") ?: 0L,
                onBack = { navController.popBackStack() },
            )
        }
        composable(
            route = Routes.NEW_CHAT,
            arguments = listOf(
                navArgument("channel") {
                    type = NavType.BoolType
                    defaultValue = false
                },
            ),
        ) { entry ->
            NewChatScreen(
                initialChannel = entry.arguments?.getBoolean("channel") ?: false,
                onBack = { navController.popBackStack() },
                onCreated = { chatId ->
                    navController.navigate(Routes.chat(chatId)) {
                        popUpTo(Routes.HOME)
                    }
                },
            )
        }
        composable(Routes.PERSONAS) {
            PersonasScreen(onBack = { navController.popBackStack() })
        }
        composable(Routes.SETTINGS) {
            SettingsScreen(
                onBack = { navController.popBackStack() },
                onEditProfile = { navController.navigate(Routes.EDIT_PROFILE) },
                onOpenPersonas = { navController.navigate(Routes.PERSONAS) },
                onOpenAbout = { navController.navigate(Routes.ABOUT) },
                onDataCleared = {
                    navController.navigate(Routes.LOGIN) {
                        popUpTo(0) { inclusive = true }
                    }
                },
            )
        }
        composable(Routes.EDIT_PROFILE) {
            EditProfileScreen(onBack = { navController.popBackStack() })
        }
        composable(Routes.ABOUT) {
            AboutScreen(onBack = { navController.popBackStack() })
        }
    }
}

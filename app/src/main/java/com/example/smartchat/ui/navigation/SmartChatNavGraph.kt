package com.example.smartchat.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.example.smartchat.ui.features.auth.LoginScreen
import com.example.smartchat.ui.features.auth.RegisterScreen
import com.example.smartchat.ui.features.chat.ChatScreen
import com.example.smartchat.ui.features.chats.ConversationListScreen
import com.example.smartchat.ui.features.contacts.ContactListScreen
import com.example.smartchat.ui.features.profile.ProfileScreen

@Composable
fun SmartChatNavGraph(
    navController: NavHostController,
    startDestination: String,
    modifier: Modifier = Modifier
) {
    NavHost(
        navController = navController,
        startDestination = startDestination,
        modifier = modifier
    ) {
        composable(Routes.LOGIN) {
            LoginScreen(
                onNavigateToRegister = { navController.navigate(Routes.REGISTER) },
                onLoginSuccess = {
                    navController.navigate(Routes.CONVERSATIONS) {
                        popUpTo(Routes.LOGIN) { inclusive = true }
                    }
                }
            )
        }
        composable(Routes.REGISTER) {
            RegisterScreen(
                onNavigateToLogin = { navController.popBackStack() },
                onRegisterSuccess = {
                    navController.navigate(Routes.CONVERSATIONS) {
                        popUpTo(Routes.LOGIN) { inclusive = true }
                    }
                }
            )
        }
        composable(Routes.CONVERSATIONS) {
            ConversationListScreen(
                onConversationClick = { conversation ->
                    navController.navigate(
                        Routes.chat(conversation.id, conversation.title)
                    )
                },
                onNavigateToContacts = {
                    navController.navigate(Routes.CONTACTS)
                },
                onLogout = {
                    navController.navigate(Routes.LOGIN) {
                        popUpTo(Routes.CONVERSATIONS) { inclusive = true }
                    }
                }
            )
        }
        composable(Routes.CONTACTS) {
            ContactListScreen(
                onBack = { navController.popBackStack() },
                onStartChat = { id, title ->
                    navController.navigate(Routes.chat(id, title)) {
                        popUpTo(Routes.CONTACTS) { inclusive = true }
                    }
                }
            )
        }
        composable(Routes.PROFILE) {
            ProfileScreen(
                onBack = { navController.popBackStack() },
                onLogout = {
                    navController.navigate(Routes.LOGIN) {
                        popUpTo(Routes.CONVERSATIONS) { inclusive = true }
                    }
                }
            )
        }
        composable(
            route = Routes.CHAT,
            arguments = listOf(
                navArgument("conversationId") { type = NavType.StringType },
                navArgument("title") { type = NavType.StringType }
            )
        ) { backStackEntry ->
            val conversationId = backStackEntry.arguments?.getString("conversationId").orEmpty()
            val title = backStackEntry.arguments?.getString("title").orEmpty()
            ChatScreen(
                conversationId = conversationId,
                title = title,
                onBack = { navController.popBackStack() }
            )
        }
    }
}

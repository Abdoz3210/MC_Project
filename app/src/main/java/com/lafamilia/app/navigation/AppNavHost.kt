package com.lafamilia.app.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lafamilia.app.push.OpenChat
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.lafamilia.app.AppGraph
import com.lafamilia.app.ui.auth.LoginScreen
import com.lafamilia.app.ui.auth.RegisterScreen
import com.lafamilia.app.ui.auth.PhoneSignInScreen
import com.lafamilia.app.ui.auth.FinishProfileScreen
import com.lafamilia.app.ui.chat.ChatScreen
import com.lafamilia.app.ui.group.GroupInfoScreen
import com.lafamilia.app.ui.app.AdaptiveChatList
import com.lafamilia.app.ui.profile.ProfileScreen
import com.lafamilia.app.ui.settings.SettingsScreen

/**
 * The map of the app: which route shows which screen.
 * The NavHost decides WHAT to show; the NavController moves between screens.
 */
@Composable
fun AppNavHost(navController: NavHostController = rememberNavController()) {

    // Session handling: a user who is already signed in skips the login screen.
    // A phone account closed before giving its name finishes that first.
    val startDestination = when {
        AppGraph.authRepository.needsName -> Screen.FinishProfile.route
        AppGraph.authRepository.isSignedIn -> Screen.ChatList.route
        else -> Screen.Login.route
    }

    val goToChatListAndForgetAuth: () -> Unit = {
        navController.navigate(Screen.ChatList.route) {
            // Whatever led here (log in, phone steps, one last step) is left behind.
            popUpTo(0) { inclusive = true }
        }
    }
    val goToFinishProfile: () -> Unit = {
        navController.navigate(Screen.FinishProfile.route) { popUpTo(0) { inclusive = true } }
    }

    // A tapped notification opens its chat (once signed in).
    val requested by OpenChat.requested.collectAsStateWithLifecycle()
    LaunchedEffect(requested) {
        val id = requested ?: return@LaunchedEffect
        if (AppGraph.authRepository.isSignedIn) {
            navController.navigate(Screen.Chat.createRoute(id)) { launchSingleTop = true }
        }
        OpenChat.requested.value = null
    }

    NavHost(navController = navController, startDestination = startDestination) {

        composable(Screen.Login.route) {
            LoginScreen(
                onLoginSuccess = goToChatListAndForgetAuth,
                onGoToRegister = { navController.navigate(Screen.Register.route) },
                onPhone = { navController.navigate(Screen.Phone.route) }
            )
        }

        composable(Screen.Phone.route) {
            PhoneSignInScreen(
                onSignedIn = goToChatListAndForgetAuth,
                onNeedsProfile = goToFinishProfile,
                onBack = { navController.popBackStack() }
            )
        }

        composable(Screen.FinishProfile.route) {
            FinishProfileScreen(onDone = goToChatListAndForgetAuth)
        }

        composable(Screen.Register.route) {
            RegisterScreen(
                onRegistered = goToChatListAndForgetAuth,
                onBack = { navController.popBackStack() },
                onPhone = { navController.navigate(Screen.Phone.route) }
            )
        }

        composable(Screen.ChatList.route) {
            AdaptiveChatList(
                onOpenChatFullScreen = { conversationId -> navController.navigate(Screen.Chat.createRoute(conversationId)) },
                onOpenProfile = { navController.navigate(Screen.Profile.route) },
                onOpenSettings = { navController.navigate(Screen.Settings.route) },
                onOpenGroupInfo = { conversationId -> navController.navigate(Screen.GroupInfo.createRoute(conversationId)) }
            )
        }

        composable(
            route = Screen.Chat.route,
            arguments = listOf(navArgument("conversationId") { type = NavType.StringType })
        ) { backStackEntry ->
            val conversationId = backStackEntry.arguments?.getString("conversationId").orEmpty()
            ChatScreen(
                conversationId = conversationId,
                onBack = { navController.popBackStack() },
                onOpenGroupInfo = { navController.navigate(Screen.GroupInfo.createRoute(it)) }
            )
        }

        composable(
            route = Screen.GroupInfo.route,
            arguments = listOf(navArgument("conversationId") { type = NavType.StringType })
        ) { backStackEntry ->
            val conversationId = backStackEntry.arguments?.getString("conversationId").orEmpty()
            GroupInfoScreen(
                conversationId = conversationId,
                onBack = { navController.popBackStack() },
                // Left or removed: back to the chat list, not to the group's chat.
                onLeft = { navController.popBackStack(Screen.ChatList.route, inclusive = false) }
            )
        }

        composable(Screen.AddPhone.route) {
            val context = androidx.compose.ui.platform.LocalContext.current
            val added = androidx.compose.ui.res.stringResource(com.lafamilia.app.R.string.phone_added)
            PhoneSignInScreen(
                onSignedIn = {},
                onNeedsProfile = {},
                onBack = { navController.popBackStack() },
                addToAccount = true,
                onAdded = {
                    android.widget.Toast.makeText(context, added, android.widget.Toast.LENGTH_SHORT).show()
                    navController.popBackStack()
                }
            )
        }

        composable(Screen.Profile.route) {
            ProfileScreen(
                onBack = { navController.popBackStack() },
                onAddPhone = { navController.navigate(Screen.AddPhone.route) },
                onSignedOut = {
                    navController.navigate(Screen.Login.route) {
                        popUpTo(Screen.ChatList.route) { inclusive = true }
                    }
                }
            )
        }

        composable(Screen.Settings.route) {
            SettingsScreen(onBack = { navController.popBackStack() })
        }
    }
}

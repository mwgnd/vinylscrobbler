package dev.lsy.vinylscrobbler.ui.nav

import androidx.compose.runtime.Composable
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import dev.lsy.vinylscrobbler.ui.screens.CollectionScreen
import dev.lsy.vinylscrobbler.ui.screens.ActivityLogScreen
import dev.lsy.vinylscrobbler.ui.screens.ConnectScreen
import dev.lsy.vinylscrobbler.ui.screens.ScrobblesScreen
import dev.lsy.vinylscrobbler.ui.screens.SettingsScreen
import dev.lsy.vinylscrobbler.ui.screens.TracklistScreen

@Composable
fun AppNavHost(startDestination: String) {
    val navController = rememberNavController()

    NavHost(navController = navController, startDestination = startDestination) {
        composable(Routes.CONNECT) {
            ConnectScreen(
                onConnected = {
                    navController.navigate(Routes.COLLECTION) {
                        popUpTo(Routes.CONNECT) { inclusive = true }
                    }
                },
                onOpenSettings = { navController.navigate(Routes.SETTINGS) },
            )
        }

        composable(Routes.COLLECTION) {
            CollectionScreen(
                onOpenRecord = { recordId -> navController.navigate(Routes.tracklist(recordId)) },
                onOpenSettings = { navController.navigate(Routes.SETTINGS) },
            )
        }

        composable(
            route = Routes.TRACKLIST,
            arguments = listOf(navArgument("recordId") { type = NavType.LongType }),
        ) { backStackEntry ->
            val recordId = backStackEntry.arguments?.getLong("recordId") ?: 0L
            TracklistScreen(
                recordId = recordId,
                onBack = { navController.popBackStack() },
                onOpenSettings = { navController.navigate(Routes.SETTINGS) },
            )
        }

        composable(Routes.SETTINGS) {
            SettingsScreen(
                onBack = { navController.popBackStack() },
                onOpenScrobbles = { navController.navigate(Routes.SCROBBLES) },
                onOpenLog = { navController.navigate(Routes.LOG) },
                onResetToStart = {
                    navController.navigate(Routes.CONNECT) {
                        popUpTo(0) { inclusive = true }
                    }
                },
            )
        }

        composable(Routes.SCROBBLES) {
            ScrobblesScreen(onBack = { navController.popBackStack() })
        }

        composable(Routes.LOG) {
            ActivityLogScreen(onBack = { navController.popBackStack() })
        }
    }
}

package dev.lsy.vinylscrobbler.ui.nav

import androidx.compose.runtime.Composable
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import dev.lsy.vinylscrobbler.data.news.ReleaseNotes
import dev.lsy.vinylscrobbler.domain.model.HitKind
import dev.lsy.vinylscrobbler.ui.components.WhatsNewDialog
import dev.lsy.vinylscrobbler.ui.screens.CollectionScreen
import dev.lsy.vinylscrobbler.ui.screens.ActivityLogScreen
import dev.lsy.vinylscrobbler.ui.screens.ConnectScreen
import dev.lsy.vinylscrobbler.ui.screens.ScrobblesScreen
import dev.lsy.vinylscrobbler.ui.screens.SearchScreen
import dev.lsy.vinylscrobbler.ui.screens.SettingsScreen
import dev.lsy.vinylscrobbler.ui.screens.TracklistOrigin
import dev.lsy.vinylscrobbler.ui.screens.TracklistScreen

@Composable
fun AppNavHost(startDestination: String, news: List<ReleaseNotes> = emptyList(), onNewsSeen: () -> Unit = {}) {
    val navController = rememberNavController()

    NavHost(navController = navController, startDestination = startDestination) {
        composable(Routes.CONNECT) {
            ConnectScreen(
                onConnected = {
                    navController.navigate(Routes.COLLECTION) {
                        popUpTo(Routes.CONNECT) { inclusive = true }
                    }
                },
                onContinueToSearch = {
                    navController.navigate(Routes.SEARCH) {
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
                origin = TracklistOrigin.Collection(recordId),
                onBack = { navController.popBackStack() },
                onOpenSettings = { navController.navigate(Routes.SETTINGS) },
            )
        }

        composable(Routes.SEARCH) {
            SearchScreen(
                onOpenHit = { hit -> navController.navigate(Routes.searchTracklist(hit)) },
                onOpenSettings = { navController.navigate(Routes.SETTINGS) },
                onDiscogsConnected = {
                    navController.navigate(Routes.COLLECTION) {
                        popUpTo(Routes.SEARCH) { inclusive = true }
                    }
                },
            )
        }

        composable(
            route = Routes.SEARCH_TRACKLIST,
            arguments = listOf(
                navArgument("kind") { type = NavType.StringType },
                navArgument("id") { type = NavType.LongType },
            ),
        ) { backStackEntry ->
            val kind = HitKind.valueOf(backStackEntry.arguments?.getString("kind") ?: HitKind.ALBUM.name)
            val id = backStackEntry.arguments?.getLong("id") ?: 0L
            TracklistScreen(
                origin = TracklistOrigin.Search(kind, id),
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

    if (news.isNotEmpty()) {
        WhatsNewDialog(
            releases = news,
            onDismiss = onNewsSeen,
            onOpenSettings = {
                onNewsSeen()
                navController.navigate(Routes.SETTINGS)
            },
        )
    }
}

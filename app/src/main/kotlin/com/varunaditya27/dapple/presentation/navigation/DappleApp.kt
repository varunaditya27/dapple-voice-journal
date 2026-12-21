package com.varunaditya27.dapple.presentation.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.navArgument
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.varunaditya27.dapple.MainActivity
import com.varunaditya27.dapple.R
import com.varunaditya27.dapple.presentation.home.HomeScreen
import com.varunaditya27.dapple.presentation.recording.RecordingScreen

object Routes {
    const val HOME = "home"
    const val MEMORIES = "memories"
    const val SEARCH = "search"
    const val RECORD = "record?confirmDiscard={confirmDiscard}"

    fun record(confirmDiscard: Boolean = false) = "record?confirmDiscard=$confirmDiscard"
}

private data class Tab(val route: String, val label: Int, val icon: ImageVector)

private val tabs = listOf(
    Tab(Routes.HOME, R.string.nav_home, Icons.Outlined.Home),
    Tab(Routes.MEMORIES, R.string.nav_memories, Icons.Outlined.AutoStories),
    Tab(Routes.SEARCH, R.string.nav_search, Icons.Outlined.Search),
)

@Composable
fun DappleApp(pendingAction: String?, onActionHandled: () -> Unit) {
    val nav = rememberNavController()
    val current by nav.currentBackStackEntryAsState()
    val onRecordScreen = current?.destination?.route == Routes.RECORD

    LaunchedEffect(pendingAction) {
        when (pendingAction) {
            MainActivity.ACTION_OPEN_RECORDING -> nav.navigate(Routes.record()) { launchSingleTop = true }
            MainActivity.ACTION_CONFIRM_DISCARD -> nav.navigate(Routes.record(confirmDiscard = true)) { launchSingleTop = true }
            else -> return@LaunchedEffect
        }
        onActionHandled()
    }

    Scaffold(
        bottomBar = {
            if (!onRecordScreen) NavigationBar {
                tabs.forEach { tab ->
                    NavigationBarItem(
                        selected = current?.destination?.route == tab.route,
                        onClick = {
                            nav.navigate(tab.route) {
                                popUpTo(nav.graph.findStartDestination().id) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = { Icon(tab.icon, contentDescription = null) },
                        label = { Text(stringResource(tab.label)) },
                    )
                }
            }
        },
    ) { padding ->
        NavHost(nav, startDestination = Routes.HOME, modifier = Modifier.padding(padding)) {
            composable(Routes.HOME) { HomeScreen(onOpenRecording = { nav.navigate(Routes.record()) { launchSingleTop = true } }) }
            listOf(Routes.MEMORIES to R.string.nav_memories, Routes.SEARCH to R.string.nav_search).forEach { (route, label) ->
                composable(route) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text(stringResource(label)) }
                }
            }
            composable(
                Routes.RECORD,
                arguments = listOf(navArgument("confirmDiscard") { type = NavType.BoolType; defaultValue = false }),
            ) { entry ->
                RecordingScreen(
                    confirmDiscardOnOpen = entry.arguments?.getBoolean("confirmDiscard") ?: false,
                    onClose = { nav.popBackStack() },
                )
            }
        }
    }
}

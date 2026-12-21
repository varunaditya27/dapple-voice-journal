package com.varunaditya27.dapple.presentation.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.varunaditya27.dapple.DappleApplication
import com.varunaditya27.dapple.MainActivity
import com.varunaditya27.dapple.R
import com.varunaditya27.dapple.presentation.common.LocalSnackbar
import com.varunaditya27.dapple.presentation.entry.EntryScreen
import com.varunaditya27.dapple.presentation.home.HomeScreen
import com.varunaditya27.dapple.presentation.memories.MemoriesScreen
import com.varunaditya27.dapple.presentation.home.rememberRecordStarter
import com.varunaditya27.dapple.presentation.lock.LockScreen
import com.varunaditya27.dapple.presentation.recording.RecordingScreen
import com.varunaditya27.dapple.recording.RecordingService
import com.varunaditya27.dapple.recording.isActive
import com.varunaditya27.dapple.presentation.search.SearchScreen
import com.varunaditya27.dapple.presentation.settings.SettingsScreen
import com.varunaditya27.dapple.presentation.trash.TrashScreen
import kotlinx.coroutines.launch

object Routes {
    const val HOME = "home"
    const val MEMORIES = "memories"
    const val SEARCH = "search"
    const val SETTINGS = "settings"
    const val TRASH = "trash"
    const val RECORD = "record?confirmDiscard={confirmDiscard}"
    const val ENTRY = "entry/{id}?play={play}"

    fun record(confirmDiscard: Boolean = false) = "record?confirmDiscard=$confirmDiscard"
    fun entry(id: String, play: Boolean = false) = "entry/$id?play=$play"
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
    val route = current?.destination?.route
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val container = (LocalContext.current.applicationContext as DappleApplication).container
    val trashedMessage = stringResource(R.string.moved_to_trash)
    val undoLabel = stringResource(R.string.undo)

    val context = LocalContext.current
    val locked by container.appLock.locked.collectAsState()
    val startRecording = rememberRecordStarter {
        RecordingService.start(context)
        nav.navigate(Routes.record()) { launchSingleTop = true }
    }

    LaunchedEffect(pendingAction) {
        when (pendingAction) {
            MainActivity.ACTION_START_RECORDING -> {
                if (container.recording.state.value.isActive) nav.navigate(Routes.record()) { launchSingleTop = true } else startRecording()
            }
            MainActivity.ACTION_OPEN_RECORDING -> nav.navigate(Routes.record()) { launchSingleTop = true }
            MainActivity.ACTION_CONFIRM_DISCARD -> nav.navigate(Routes.record(confirmDiscard = true)) { launchSingleTop = true }
            else -> return@LaunchedEffect
        }
        onActionHandled()
    }

    CompositionLocalProvider(LocalSnackbar provides snackbar) {
      Box {
        Scaffold(
            snackbarHost = { SnackbarHost(snackbar) },
            bottomBar = {
                if (tabs.any { it.route == route }) NavigationBar {
                    tabs.forEach { tab ->
                        NavigationBarItem(
                            selected = route == tab.route,
                            onClick = {
                                nav.navigate(tab.route) {
                                    popUpTo(nav.graph.findStartDestination().id) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = { Icon(tab.icon, contentDescription = null) },
                            label = { Text(stringResource(tab.label)) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                selectedTextColor = MaterialTheme.colorScheme.onSurface,
                                indicatorColor = MaterialTheme.colorScheme.secondaryContainer,
                            ),
                        )
                    }
                }
            },
        ) { padding ->
            NavHost(nav, startDestination = Routes.HOME, modifier = Modifier.padding(padding)) {
                composable(Routes.HOME) {
                    HomeScreen(
                        onOpenRecording = { nav.navigate(Routes.record()) { launchSingleTop = true } },
                        onOpenEntry = { id, play -> nav.navigate(Routes.entry(id, play)) },
                        onViewAll = { nav.openTab(Routes.MEMORIES) },
                        onOpenSettings = { nav.navigate(Routes.SETTINGS) },
                    )
                }
                composable(Routes.MEMORIES) { MemoriesScreen(onOpenEntry = { id, play -> nav.navigate(Routes.entry(id, play)) }) }
                composable(Routes.SEARCH) { SearchScreen(onOpenEntry = { id, play -> nav.navigate(Routes.entry(id, play)) }) }
                composable(Routes.SETTINGS) { SettingsScreen(onBack = { nav.popBackStack() }, onOpenTrash = { nav.navigate(Routes.TRASH) }) }
                composable(Routes.TRASH) { TrashScreen(onBack = { nav.popBackStack() }) }
                composable(
                    Routes.RECORD,
                    arguments = listOf(navArgument("confirmDiscard") { type = NavType.BoolType; defaultValue = false }),
                ) { entry ->
                    RecordingScreen(
                        confirmDiscardOnOpen = entry.arguments?.getBoolean("confirmDiscard") ?: false,
                        onClose = { nav.popBackStack() },
                    )
                }
                composable(
                    Routes.ENTRY,
                    arguments = listOf(
                        navArgument("id") { type = NavType.StringType },
                        navArgument("play") { type = NavType.BoolType; defaultValue = false },
                    ),
                ) { entry ->
                    val id = entry.arguments?.getString("id").orEmpty()
                    EntryScreen(
                        id = id,
                        autoplay = entry.arguments?.getBoolean("play") ?: false,
                        onBack = { nav.popBackStack() },
                        onTrashed = { trashedId ->
                            scope.launch {
                                if (snackbar.showSnackbar(trashedMessage, undoLabel) == SnackbarResult.ActionPerformed) {
                                    container.entries.restore(trashedId)
                                }
                            }
                        },
                    )
                }
            }
        }
        // Capture stays possible while locked: the recording screen shows no memories.
        if (locked && route != Routes.RECORD) LockScreen(container.appLock::unlock)
      }
    }
}

private fun NavHostController.openTab(route: String) = navigate(route) {
    popUpTo(graph.findStartDestination().id) { saveState = true }
    launchSingleTop = true
    restoreState = true
}

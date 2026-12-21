package com.varunaditya27.dapple.presentation.navigation

import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import com.varunaditya27.dapple.core.design.screen
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.varunaditya27.dapple.DappleApplication
import com.varunaditya27.dapple.MainActivity
import com.varunaditya27.dapple.R
import com.varunaditya27.dapple.core.design.DappleGround
import com.varunaditya27.dapple.core.design.LocalSharedTransition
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

private val BAR_HEIGHT = 100.dp

/** +1 when moving to a tab on the right, -1 to the left, 0 when either end is not a tab. */
private fun tabDirection(from: String?, to: String?): Int {
    val a = tabs.indexOfFirst { it.route == from }
    val b = tabs.indexOfFirst { it.route == to }
    return if (a < 0 || b < 0) 0 else (b - a).coerceIn(-1, 1)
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
    val motion = MaterialTheme.motionScheme
    val effects = motion.defaultEffectsSpec<Float>()
    val spatial = motion.defaultSpatialSpec<Float>()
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
      DappleGround(Modifier.fillMaxSize()) {
        Scaffold(
            snackbarHost = { SnackbarHost(snackbar) },
            containerColor = Color.Transparent,
            bottomBar = {
                if (tabs.any { it.route == route }) {
                    val items = tabs.map { NavItem(it.route, stringResource(it.label), it.icon) }
                    FloatingNavBar(items, route, onSelect = { nav.openTab(it) })
                }
            },
        ) { padding ->
            val showBar = tabs.any { it.route == route }
            val layoutDir = LocalLayoutDirection.current
            val barInset = if (showBar) BAR_HEIGHT + padding.calculateBottomPadding() else 0.dp
            SharedTransitionLayout(
                Modifier.padding(
                    start = padding.calculateStartPadding(layoutDir),
                    top = padding.calculateTopPadding(),
                    end = padding.calculateEndPadding(layoutDir),
                    bottom = if (showBar) 0.dp else padding.calculateBottomPadding(),
                ),
            ) {
              CompositionLocalProvider(LocalSharedTransition provides this, LocalBarInset provides barInset) {
            NavHost(
                nav,
                startDestination = Routes.HOME,
                modifier = Modifier.fillMaxSize(),
                enterTransition = {
                    val dir = tabDirection(initialState.destination.route, targetState.destination.route)
                    if (dir != 0) slideInHorizontally(motion.defaultSpatialSpec()) { dir * it / 3 } + fadeIn(effects) + scaleIn(spatial, initialScale = 0.94f)
                    else fadeIn(effects) + scaleIn(spatial, initialScale = 0.96f)
                },
                exitTransition = {
                    val dir = tabDirection(initialState.destination.route, targetState.destination.route)
                    if (dir != 0) slideOutHorizontally(motion.defaultSpatialSpec()) { -dir * it / 3 } + fadeOut(effects) + scaleOut(spatial, targetScale = 0.94f)
                    else fadeOut(effects)
                },
                popEnterTransition = { fadeIn(effects) },
                popExitTransition = { fadeOut(effects) + scaleOut(spatial, targetScale = 0.96f) },
            ) {
                screen(Routes.HOME) {
                    HomeScreen(
                        onOpenRecording = { nav.navigate(Routes.record()) { launchSingleTop = true } },
                        onOpenEntry = { id, play -> nav.navigate(Routes.entry(id, play)) },
                        onViewAll = { nav.openTab(Routes.MEMORIES) },
                        onOpenSettings = { nav.navigate(Routes.SETTINGS) },
                    )
                }
                screen(Routes.MEMORIES) { MemoriesScreen(onOpenEntry = { id, play -> nav.navigate(Routes.entry(id, play)) }) }
                screen(Routes.SEARCH) { SearchScreen(onOpenEntry = { id, play -> nav.navigate(Routes.entry(id, play)) }) }
                screen(Routes.SETTINGS) { SettingsScreen(onBack = { nav.popBackStack() }, onOpenTrash = { nav.navigate(Routes.TRASH) }) }
                screen(Routes.TRASH) { TrashScreen(onBack = { nav.popBackStack() }) }
                screen(
                    Routes.RECORD,
                    arguments = listOf(navArgument("confirmDiscard") { type = NavType.BoolType; defaultValue = false }),
                ) { entry ->
                    RecordingScreen(
                        confirmDiscardOnOpen = entry.arguments?.getBoolean("confirmDiscard") ?: false,
                        onClose = { nav.popBackStack() },
                    )
                }
                screen(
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

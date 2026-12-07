package com.tamillive.tv.ui.nav

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.tamillive.tv.ui.MainViewModel
import com.tamillive.tv.ui.components.GoodbyeOverlay
import com.tamillive.tv.ui.components.MiniPlayer
import com.tamillive.tv.ui.screens.FavoritesScreen
import com.tamillive.tv.ui.screens.HomeScreen
import com.tamillive.tv.ui.screens.PlayerScreen
import com.tamillive.tv.ui.screens.SearchScreen
import com.tamillive.tv.ui.screens.SettingsScreen
import com.tamillive.tv.ui.screens.SplashScreen
import kotlinx.coroutines.delay

object Routes {
    const val HOME = "home"
    const val FAV = "favorites"
    const val SEARCH = "search"
    const val SETTINGS = "settings"
    const val PLAYER = "player"
}

private data class Tab(val route: String, val label: String, val icon: ImageVector, val selectedIcon: ImageVector)

private val tabs = listOf(
    Tab(Routes.HOME, "Home", Icons.Outlined.Home, Icons.Filled.Home),
    Tab(Routes.FAV, "Favorites", Icons.Outlined.StarBorder, Icons.Filled.Star),
    Tab(Routes.SEARCH, "Search", Icons.Outlined.Search, Icons.Filled.Search),
    Tab(Routes.SETTINGS, "Settings", Icons.Outlined.Settings, Icons.Filled.Settings)
)

@Composable
fun AppRoot(vm: MainViewModel, pip: Boolean, onEnterPip: () -> Unit, onExit: () -> Unit) {
    var splash by remember { mutableStateOf(true) }
    var goodbye by remember { mutableStateOf(false) }
    val nav = rememberNavController()
    val backStack by nav.currentBackStackEntryAsState()
    val route = backStack?.destination?.route
    val onTab = route in tabs.map { it.route }
    val ps by vm.player.state.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }

    LaunchedEffect(Unit) { vm.messages.collect { snackbar.showSnackbar(it) } }
    LaunchedEffect(goodbye) {
        if (goodbye) { vm.player.stop(); delay(2200); onExit() }
    }

    val openPlayer: () -> Unit = remember(nav) { { nav.navigate(Routes.PLAYER) { launchSingleTop = true } } }
    val pipState = rememberUpdatedState(pip)
    val enterPipState = rememberUpdatedState(onEnterPip)
    fun goTab(r: String) {
        nav.navigate(r) {
            popUpTo(nav.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    BackHandler(enabled = onTab && !splash && !goodbye) {
        if (route != Routes.HOME) goTab(Routes.HOME) else goodbye = true
    }

    Box(Modifier.fillMaxSize()) {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            snackbarHost = { SnackbarHost(snackbar) },
            bottomBar = {
                Column {
                    if (route != Routes.PLAYER && ps.channel != null) {
                        MiniPlayer(
                            state = ps,
                            onOpen = openPlayer,
                            onToggle = { vm.player.togglePlayPause() },
                            onClose = { vm.player.stop() }
                        )
                    }
                    if (onTab) {
                        NavigationBar(containerColor = MaterialTheme.colorScheme.surfaceContainer) {
                            tabs.forEach { t ->
                                val selected = route == t.route
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { goTab(t.route) },
                                    icon = { Icon(if (selected) t.selectedIcon else t.icon, t.label) },
                                    label = { Text(t.label) },
                                    colors = NavigationBarItemDefaults.colors(indicatorColor = MaterialTheme.colorScheme.primaryContainer)
                                )
                            }
                        }
                    }
                }
            }
        ) { inner ->
            NavHost(
                navController = nav,
                startDestination = Routes.HOME,
                modifier = Modifier.padding(inner),
                enterTransition = { fadeIn(tween(220)) },
                exitTransition = { fadeOut(tween(160)) },
                popEnterTransition = { fadeIn(tween(220)) },
                popExitTransition = { fadeOut(tween(160)) }
            ) {
                composable(Routes.HOME) { HomeScreen(vm, onOpenPlayer = openPlayer) }
                composable(Routes.FAV) { FavoritesScreen(vm, onOpenPlayer = openPlayer) }
                composable(Routes.SEARCH) { SearchScreen(vm, onOpenPlayer = openPlayer) }
                composable(Routes.SETTINGS) { SettingsScreen(vm) }
                composable(
                    Routes.PLAYER,
                    enterTransition = { slideInVertically(tween(320)) { it / 2 } + fadeIn(tween(320)) },
                    exitTransition = { fadeOut(tween(160)) },
                    popEnterTransition = { fadeIn(tween(200)) },
                    popExitTransition = { slideOutVertically(tween(280)) { it / 2 } + fadeOut(tween(280)) }
                ) {
                    PlayerScreen(vm, pip = pipState.value, onBack = { nav.popBackStack() }, onEnterPip = { enterPipState.value() })
                }
            }
        }

        AnimatedVisibility(visible = splash, exit = fadeOut(tween(500))) {
            SplashScreen(onDone = { splash = false })
        }
        GoodbyeOverlay(visible = goodbye)
    }
}

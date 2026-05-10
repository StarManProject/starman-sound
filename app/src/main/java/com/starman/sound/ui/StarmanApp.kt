package com.starman.sound.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.outlined.PlayCircleOutline
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.starman.sound.ui.components.StarfieldBackground
import com.starman.sound.ui.screens.equalizer.EqualizerScreen
import com.starman.sound.ui.screens.library.LibraryScreen
import com.starman.sound.ui.screens.player.PlayerScreen
import com.starman.sound.ui.screens.settings.SettingsScreen

private enum class Tab(val route: String, val label: String, val icon: ImageVector) {
    Library("library", "Library", Icons.Outlined.LibraryMusic),
    Player("player", "Player", Icons.Outlined.PlayCircleOutline),
    Equalizer("equalizer", "EQ", Icons.Outlined.GraphicEq),
    Settings("settings", "Settings", Icons.Outlined.Settings)
}

@Composable
fun StarmanApp() {
    val navController = rememberNavController()
    val backStack by navController.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route

    Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
        StarfieldBackground(modifier = Modifier.fillMaxSize())

        Scaffold(
            containerColor = Color.Transparent,
            bottomBar = {
                NavigationBar(containerColor = Color(0x88141A3B)) {
                    Tab.entries.forEach { tab ->
                        val selected = currentRoute?.let { it == tab.route } == true ||
                            backStack?.destination?.hierarchy?.any { it.route == tab.route } == true
                        NavigationBarItem(
                            selected = selected,
                            onClick = {
                                navController.navigate(tab.route) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = { Icon(tab.icon, contentDescription = tab.label) },
                            label = { Text(tab.label) }
                        )
                    }
                }
            }
        ) { padding ->
            NavHost(
                navController = navController,
                startDestination = Tab.Library.route,
                modifier = Modifier.fillMaxSize().padding(padding)
            ) {
                composable(Tab.Library.route) {
                    LibraryScreen(onOpenPlayer = { navController.navigate(Tab.Player.route) })
                }
                composable(Tab.Player.route) { PlayerScreen() }
                composable(Tab.Equalizer.route) { EqualizerScreen() }
                composable(Tab.Settings.route) { SettingsScreen() }
            }
        }
    }
}

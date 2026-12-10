package com.example.ui.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.model.AppRoute
import com.example.ui.screens.CameraScreen
import com.example.ui.screens.DictionaryScreen
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LearningScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.VoiceScreen
import com.example.ui.viewmodel.AppContainer
import com.example.ui.viewmodel.CameraViewModel
import com.example.ui.viewmodel.HistoryViewModel
import com.example.ui.viewmodel.HomeViewModel
import com.example.ui.viewmodel.LibraryTab
import com.example.ui.viewmodel.ProfileViewModel
import com.example.ui.viewmodel.ToolsViewModel
import com.example.ui.viewmodel.VoiceTabMode
import com.example.ui.viewmodel.VoiceViewModel

private data class TopNavItem(
    val route: AppRoute,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val primaryNavItems = listOf(
    TopNavItem(AppRoute.Home, "Home", Icons.Filled.Home, Icons.Outlined.Home, "nav_home"),
    TopNavItem(AppRoute.Voice, "Voice", Icons.Filled.Mic, Icons.Outlined.Mic, "nav_voice"),
    TopNavItem(AppRoute.Camera, "Camera", Icons.Filled.CameraAlt, Icons.Outlined.CameraAlt, "nav_camera"),
    TopNavItem(AppRoute.History, "History", Icons.Filled.History, Icons.Outlined.History, "nav_history"),
    TopNavItem(AppRoute.Profile, "Profile", Icons.Filled.Person, Icons.Outlined.Person, "nav_profile")
)

@Composable
fun BhashaBridgeApp(
    appContainer: AppContainer
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination

    val homeViewModel: HomeViewModel = viewModel(factory = appContainer.viewModelFactory)
    val voiceViewModel: VoiceViewModel = viewModel(factory = appContainer.viewModelFactory)
    val cameraViewModel: CameraViewModel = viewModel(factory = appContainer.viewModelFactory)
    val historyViewModel: HistoryViewModel = viewModel(factory = appContainer.viewModelFactory)
    val toolsViewModel: ToolsViewModel = viewModel(factory = appContainer.viewModelFactory)
    val profileViewModel: ProfileViewModel = viewModel(factory = appContainer.viewModelFactory)

    var pendingVoiceMode by remember { mutableStateOf<VoiceTabMode?>(null) }
    var pendingLibraryTab by remember { mutableStateOf<LibraryTab?>(null) }

    val showPrimaryChrome = currentDestination == null || primaryNavItems.any { item ->
        currentDestination.hasRoute(item.route::class)
    }

    fun navigateTopLevel(route: AppRoute) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            bottomBar = {
                if (showPrimaryChrome && !useRail) {
                    NavigationBar(
                        windowInsets = WindowInsets.navigationBars,
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 4.dp
                    ) {
                        primaryNavItems.forEach { item ->
                            val selected = currentDestination?.hasRoute(item.route::class) == true
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateTopLevel(item.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = item.label
                                    )
                                },
                                label = { Text(item.label, maxLines = 1) },
                                modifier = Modifier.testTag(item.testTag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (showPrimaryChrome && useRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        primaryNavItems.forEach { item ->
                            val selected = currentDestination?.hasRoute(item.route::class) == true
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTopLevel(item.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = item.label
                                    )
                                },
                                label = { Text(item.label) },
                                modifier = Modifier.testTag(item.testTag)
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f)) {
                    NavHost(
                        navController = navController,
                        startDestination = AppRoute.Home
                    ) {
                        composable<AppRoute.Home> {
                            HomeScreen(
                                viewModel = homeViewModel,
                                onOpenDictionary = { navController.navigate(AppRoute.Dictionary) },
                                onOpenLearning = { navController.navigate(AppRoute.Learning) },
                                onOpenPhrasebook = {
                                    pendingLibraryTab = LibraryTab.PHRASEBOOK
                                    navigateTopLevel(AppRoute.History)
                                },
                                onOpenConversation = {
                                    pendingVoiceMode = VoiceTabMode.CONVERSATION
                                    navigateTopLevel(AppRoute.Voice)
                                }
                            )
                        }
                        composable<AppRoute.Voice> {
                            VoiceScreen(
                                viewModel = voiceViewModel,
                                initialMode = pendingVoiceMode
                            )
                            pendingVoiceMode = null
                        }
                        composable<AppRoute.Camera> {
                            CameraScreen(viewModel = cameraViewModel)
                        }
                        composable<AppRoute.History> {
                            HistoryScreen(
                                viewModel = historyViewModel,
                                initialTab = pendingLibraryTab,
                                onOpenRecordInHome = { record ->
                                    homeViewModel.loadFromRecord(record)
                                    navigateTopLevel(AppRoute.Home)
                                }
                            )
                            pendingLibraryTab = null
                        }
                        composable<AppRoute.Profile> {
                            ProfileScreen(viewModel = profileViewModel)
                        }
                        composable<AppRoute.Dictionary> {
                            DictionaryScreen(
                                viewModel = toolsViewModel,
                                onBack = { navController.popBackStack() }
                            )
                        }
                        composable<AppRoute.Learning> {
                            LearningScreen(
                                viewModel = toolsViewModel,
                                onBack = { navController.popBackStack() }
                            )
                        }
                    }
                }
            }
        }
    }
}

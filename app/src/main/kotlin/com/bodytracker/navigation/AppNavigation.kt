package com.bodytracker.navigation

import androidx.annotation.StringRes
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ShowChart
import androidx.compose.material.icons.automirrored.outlined.ShowChart
import androidx.compose.material.icons.filled.MonitorWeight
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Straighten
import androidx.compose.material.icons.outlined.MonitorWeight
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Straighten
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.bodytracker.R
import com.bodytracker.data.BodySite
import com.bodytracker.ui.body.BodyScreen
import com.bodytracker.ui.body.BodySiteScreen
import com.bodytracker.ui.body.BodyViewModel
import com.bodytracker.ui.body.MeasureScreen
import com.bodytracker.ui.camera.CameraScreen
import com.bodytracker.ui.chart.ChartScreen
import com.bodytracker.ui.home.HomeScreen
import com.bodytracker.ui.home.HomeViewModel
import com.bodytracker.ui.photos.PhotoGridScreen
import com.bodytracker.ui.photos.PhotoViewerScreen
import com.bodytracker.ui.settings.SettingsScreen

private data class BottomNavItem(
    val route: String,
    @StringRes val label: Int,
    val icon: ImageVector,
    val selectedIcon: ImageVector
)

private val bottomNavItems = listOf(
    BottomNavItem("home", R.string.weight, Icons.Outlined.MonitorWeight, Icons.Filled.MonitorWeight),
    BottomNavItem("chart", R.string.progress, Icons.AutoMirrored.Outlined.ShowChart, Icons.AutoMirrored.Filled.ShowChart),
    BottomNavItem("body", R.string.body, Icons.Outlined.Straighten, Icons.Filled.Straighten),
    BottomNavItem("photos", R.string.photos, Icons.Outlined.PhotoLibrary, Icons.Filled.PhotoLibrary),
)

@Composable
fun AppNavigation() {
    val navController = rememberNavController()
    val homeViewModel: HomeViewModel = viewModel(factory = HomeViewModel.Factory)
    val bodyViewModel: BodyViewModel = viewModel(factory = BodyViewModel.Factory)
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination

    val showBottomBar = currentDestination?.route in bottomNavItems.map { it.route }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            if (showBottomBar) {
                NavigationBar {
                    bottomNavItems.forEach { item ->
                        val selected = currentDestination?.hierarchy?.any { it.route == item.route } == true
                        NavigationBarItem(
                            icon = {
                                Icon(if (selected) item.selectedIcon else item.icon, contentDescription = null)
                            },
                            label = { Text(stringResource(item.label)) },
                            selected = selected,
                            onClick = {
                                navController.navigate(item.route) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            }
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = "home",
            enterTransition = { fadeIn(tween(200)) },
            exitTransition = { fadeOut(tween(200)) }
        ) {
            composable("home") {
                HomeScreen(
                    navController = navController,
                    viewModel = homeViewModel,
                    modifier = Modifier.padding(innerPadding)
                )
            }
            composable("chart") {
                ChartScreen(viewModel = homeViewModel, modifier = Modifier.padding(innerPadding))
            }
            composable("photos") {
                PhotoGridScreen(
                    viewModel = homeViewModel,
                    onOpenPhoto = { navController.navigate("photo/${it.id}") },
                    modifier = Modifier.padding(innerPadding)
                )
            }
            composable(
                "photo/{id}",
                arguments = listOf(navArgument("id") { type = NavType.LongType })
            ) { backStackEntry ->
                PhotoViewerScreen(
                    viewModel = homeViewModel,
                    entryId = backStackEntry.arguments!!.getLong("id"),
                    onClose = { navController.popBackStack("photos", inclusive = false) }
                )
            }
            composable("body") {
                BodyScreen(
                    viewModel = bodyViewModel,
                    onMeasure = { navController.navigate("measure") },
                    onOpenSite = { navController.navigate("body/${it.key}") },
                    modifier = Modifier.padding(innerPadding)
                )
            }
            composable("body/{site}") { backStackEntry ->
                BodySite.fromKey(backStackEntry.arguments?.getString("site"))?.let { site ->
                    BodySiteScreen(
                        viewModel = bodyViewModel,
                        site = site,
                        onBack = { navController.popBackStack("body", inclusive = false) },
                        modifier = Modifier.padding(innerPadding)
                    )
                }
            }
            composable("measure") {
                MeasureScreen(
                    bodyViewModel = bodyViewModel,
                    onBack = { navController.popBackStack("body", inclusive = false) },
                    modifier = Modifier.padding(innerPadding)
                )
            }
            composable("settings") {
                SettingsScreen(
                    onBack = { navController.popBackStack("home", inclusive = false) },
                    modifier = Modifier.padding(innerPadding)
                )
            }
            composable("camera") {
                // Black behind the system bars; the preview keeps its size between them
                Box(Modifier.fillMaxSize().background(Color.Black).padding(innerPadding)) {
                    CameraScreen(
                        onSave = { path ->
                            homeViewModel.setPendingPhoto(path)
                            homeViewModel.saveEntry()
                            navController.popBackStack()
                        },
                        onBack = { navController.popBackStack() }
                    )
                }
            }
        }
    }
}

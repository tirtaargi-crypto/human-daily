package com.huly.app

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.huly.designsystem.Huly
import com.huly.domain.UserPreferences
import com.huly.feature.home.HomeScreen
import com.huly.feature.insights.InsightsScreen
import com.huly.feature.modules.ModulesScreen
import com.huly.feature.profile.AboutScreen
import com.huly.feature.profile.GalleryScreen
import com.huly.feature.profile.ProfileScreen
import com.huly.navigation.HulyBottomBar
import com.huly.navigation.Routes
import com.huly.navigation.TopLevel
import com.huly.navigation.navigateTopLevel

@Composable
fun HulyRoot(preferences: UserPreferences, viewModel: MainViewModel) {
    val navController = rememberNavController()
    val entry by navController.currentBackStackEntryAsState()
    val route = entry?.destination?.route.orEmpty()
    val current = TopLevel.entries.firstOrNull { route.substringBefore('/') == it.route } ?: TopLevel.HOME

    Scaffold(
        containerColor = Huly.colors.background,
        bottomBar = {
            HulyBottomBar(current) {
                // Tapping the active tab returns to its root.
                if (it == current) navController.popBackStack(it.route, inclusive = false)
                else navController.navigateTopLevel(it.route)
            }
        },
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            NavHost(navController, startDestination = TopLevel.HOME.route) {
                composable(TopLevel.HOME.route) { HomeScreen(preferences.name) }
                composable(TopLevel.MODULES.route) { ModulesScreen() }
                composable(TopLevel.INSIGHTS.route) { InsightsScreen() }
                composable(TopLevel.PROFILE.route) {
                    ProfileScreen(
                        preferences = preferences,
                        onStyle = { viewModel.setStyle(it) },
                        onMode = { viewModel.setMode(it) },
                        onName = { viewModel.setName(it) },
                        onAbout = { navController.navigate(Routes.ABOUT) },
                        onGallery = if (BuildConfig.DEBUG) {
                            { navController.navigate(Routes.GALLERY) }
                        } else null,
                    )
                }
                composable(Routes.ABOUT) { AboutScreen(BuildConfig.VERSION_NAME, { navController.popBackStack() }) }
                if (BuildConfig.DEBUG) {
                    composable(Routes.GALLERY) { GalleryScreen({ navController.popBackStack() }) }
                }
            }
        }
    }
}

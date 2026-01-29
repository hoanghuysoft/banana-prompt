package com.techfox.bananaprompt.navigation

import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.techfox.bananaprompt.ui.screens.AddPromptScreen
import com.techfox.bananaprompt.ui.screens.EditPromptScreen
import com.techfox.bananaprompt.ui.screens.HomeScreen
import com.techfox.bananaprompt.ui.screens.PromptDetailScreen
import com.techfox.bananaprompt.ui.screens.SettingsScreen

sealed class Screen(val route: String) {
    object Home : Screen("home")
    object Search : Screen("search")
    object Gallery : Screen("gallery")
    object AddPrompt : Screen("add_prompt")
    object PromptDetail : Screen("prompt_detail/{promptId}") {
        fun createRoute(promptId: String) = "prompt_detail/$promptId"
    }

    object Settings : Screen("settings")
    object EditPrompt : Screen("edit_prompt/{promptId}") {
        fun createRoute(promptId: String) = "edit_prompt/$promptId"
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalSharedTransitionApi::class)
@Composable
fun AppNavHost(
    navController: NavHostController,
    modifier: Modifier = Modifier,
    startDestination: String = Screen.Home.route,
    onNavigationVisibilityChanged: (Boolean) -> Unit = {}
) {
    SharedTransitionLayout {
        NavHost(
            navController = navController,
            startDestination = startDestination,
            modifier = modifier
        ) {
            composable(
                Screen.Home.route,
                enterTransition = { // Define enter transition for Home
                    slideInHorizontally(initialOffsetX = { -300 }) + fadeIn()
                },
                exitTransition = { // Define exit transition when leaving Home
                    slideOutHorizontally(targetOffsetX = { -300 }) + fadeOut()
                },
                popEnterTransition = { // Define enter transition when navigating back to Home
                    slideInHorizontally(initialOffsetX = { -300 }) + fadeIn()
                },
                popExitTransition = { // Define exit transition when Home is popped from back stack
                    slideOutHorizontally(targetOffsetX = { 300 }) + fadeOut()
                }
            ) {
                onNavigationVisibilityChanged(true)
                HomeScreen(
                    navController = navController,
                    sharedTransitionScope = this@SharedTransitionLayout,
                    animatedVisibilityScope = this@composable
                )
            }

            composable(Screen.AddPrompt.route) {
                onNavigationVisibilityChanged(false)
                AddPromptScreen(navController = navController)
            }

            composable(
                Screen.Search.route,
                enterTransition = {
                    slideInHorizontally(initialOffsetX = { 300 }) + fadeIn()
                },
                exitTransition = {
                    slideOutHorizontally(targetOffsetX = { -300 }) + fadeOut()
                },
                popEnterTransition = {
                    slideInHorizontally(initialOffsetX = { -300 }) + fadeIn()
                },
                popExitTransition = {
                    slideOutHorizontally(targetOffsetX = { 300 }) + fadeOut()
                }
            ) {
                onNavigationVisibilityChanged(true)
                com.techfox.bananaprompt.ui.screens.SearchScreen(
                    navController = navController,
                    sharedTransitionScope = this@SharedTransitionLayout,
                    animatedVisibilityScope = this@composable
                )
            }

            composable(
                Screen.Gallery.route,
                enterTransition = {
                    slideInHorizontally(initialOffsetX = { 300 }) + fadeIn()
                },
                exitTransition = {
                    slideOutHorizontally(targetOffsetX = { -300 }) + fadeOut()
                },
                popEnterTransition = {
                    slideInHorizontally(initialOffsetX = { -300 }) + fadeIn()
                },
                popExitTransition = {
                    slideOutHorizontally(targetOffsetX = { 300 }) + fadeOut()
                }
            ) {
                onNavigationVisibilityChanged(true)
                com.techfox.bananaprompt.ui.screens.GalleryScreen(
                    navController = navController,
                    sharedTransitionScope = this@SharedTransitionLayout,
                    animatedVisibilityScope = this@composable
                )
            }


            composable(
                route = Screen.PromptDetail.route,
                arguments = listOf(navArgument("promptId") { type = NavType.StringType }),
                enterTransition = {
                    slideInHorizontally(initialOffsetX = { 300 }) + fadeIn()
                },
                exitTransition = {
                    slideOutHorizontally(targetOffsetX = { 300 }) + fadeOut()
                },
                popEnterTransition = {
                    slideInHorizontally(initialOffsetX = { -300 }) + fadeIn()
                },
                popExitTransition = {
                    slideOutHorizontally(targetOffsetX = { 300 }) + fadeOut()
                }
            ) { backStackEntry ->
                onNavigationVisibilityChanged(false) // Hide navigation for detail screen
                val promptId = backStackEntry.arguments?.getString("promptId")
                PromptDetailScreen(
                    navController = navController,
                    promptId = promptId,
                    sharedTransitionScope = this@SharedTransitionLayout,
                    animatedVisibilityScope = this@composable
                )
            }

            composable(
                Screen.Settings.route,
                enterTransition = { // Define enter transition for Home
                    slideInHorizontally(initialOffsetX = { -300 }) + fadeIn()
                },
                exitTransition = { // Define exit transition when leaving Home
                    slideOutHorizontally(targetOffsetX = { -300 }) + fadeOut()
                },
                popEnterTransition = { // Define enter transition when navigating back to Home
                    slideInHorizontally(initialOffsetX = { -300 }) + fadeIn()
                },
                popExitTransition = { // Define exit transition when Home is popped from back stack
                    slideOutHorizontally(targetOffsetX = { 300 }) + fadeOut()
                }
            ) {
                onNavigationVisibilityChanged(true)
                SettingsScreen()
            }

            composable(
                route = Screen.EditPrompt.route,
                enterTransition = { // Define enter transition for Home
                    slideInHorizontally(initialOffsetX = { -300 }) + fadeIn()
                },
                exitTransition = { // Define exit transition when leaving Home
                    slideOutHorizontally(targetOffsetX = { -300 }) + fadeOut()
                },
                popEnterTransition = { // Define enter transition when navigating back to Home
                    slideInHorizontally(initialOffsetX = { -300 }) + fadeIn()
                },
                popExitTransition = { // Define exit transition when Home is popped from back stack
                    slideOutHorizontally(targetOffsetX = { 300 }) + fadeOut()
                },
                arguments = listOf(navArgument("promptId") {
                    type = NavType.StringType
                    nullable = false
                })
            ) { backStackEntry ->
                onNavigationVisibilityChanged(false) // Hide navigation for edit screen
                val promptId = backStackEntry.arguments?.getString("promptId")
                if (promptId != null) {
                    EditPromptScreen(navController = navController, promptId = promptId)
                } else {
                    navController.popBackStack()
                }
            }
        }
    }
}
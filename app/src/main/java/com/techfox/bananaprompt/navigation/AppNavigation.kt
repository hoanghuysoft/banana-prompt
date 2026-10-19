package com.techfox.bananaprompt.navigation

import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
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
import com.techfox.bananaprompt.ui.screens.HomeScreen
import com.techfox.bananaprompt.ui.screens.IngredientScreen
import com.techfox.bananaprompt.ui.screens.PromptDetailScreen
import com.techfox.bananaprompt.ui.screens.SearchScreen
import com.techfox.bananaprompt.ui.screens.SettingsScreen

sealed class Screen(val route: String) {
    object Home : Screen("home")
    object Search : Screen("search")
    object Ingredient : Screen("ingredient")
    object Settings : Screen("settings")
    object AddPrompt : Screen("add_prompt")
    object PromptDetail : Screen("prompt_detail/{promptId}") {
        fun createRoute(promptId: String) = "prompt_detail/$promptId"
    }
    object EditPrompt : Screen("edit_prompt/{promptId}") {
        fun createRoute(promptId: String) = "edit_prompt/$promptId"
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalSharedTransitionApi::class)
@Composable
fun AppNavHost(
    navController: NavHostController,
    modifier: Modifier = Modifier,
    startDestination: String = Screen.Home.route
) {
    SharedTransitionLayout {
        NavHost(
            navController = navController,
            startDestination = startDestination,
            modifier = modifier,
            enterTransition = {
                slideInHorizontally(
                    initialOffsetX = { it },
                    animationSpec = tween(350, easing = FastOutSlowInEasing)
                ) + fadeIn(animationSpec = tween(250))
            },
            exitTransition = {
                slideOutHorizontally(
                    targetOffsetX = { -it / 3 },
                    animationSpec = tween(350, easing = FastOutSlowInEasing)
                ) + fadeOut(animationSpec = tween(250))
            },
            popEnterTransition = {
                slideInHorizontally(
                    initialOffsetX = { -it / 3 },
                    animationSpec = tween(350, easing = FastOutSlowInEasing)
                ) + fadeIn(animationSpec = tween(250))
            },
            popExitTransition = {
                slideOutHorizontally(
                    targetOffsetX = { it },
                    animationSpec = tween(350, easing = FastOutSlowInEasing)
                ) + fadeOut(animationSpec = tween(250))
            }
        ) {
            composable(Screen.Home.route) {
                HomeScreen(
                    navController = navController,
                    sharedTransitionScope = this@SharedTransitionLayout,
                    animatedVisibilityScope = this@composable
                )
            }

            composable(Screen.Search.route) {
                SearchScreen(
                    navController = navController,
                    sharedTransitionScope = this@SharedTransitionLayout,
                    animatedVisibilityScope = this@composable
                )
            }

            composable(Screen.Ingredient.route) {
                IngredientScreen(
                    navController = navController,
                    sharedTransitionScope = this@SharedTransitionLayout,
                    animatedVisibilityScope = this@composable
                )
            }

            composable(Screen.Settings.route) {
                SettingsScreen()
            }

            composable(Screen.AddPrompt.route) {
                AddPromptScreen(navController = navController)
            }

            composable(
                route = Screen.PromptDetail.route,
                arguments = listOf(navArgument("promptId") { type = NavType.StringType })
            ) { backStackEntry ->
                val promptId = backStackEntry.arguments?.getString("promptId")
                PromptDetailScreen(
                    navController = navController,
                    promptId = promptId,
                    sharedTransitionScope = this@SharedTransitionLayout,
                    animatedVisibilityScope = this@composable
                )
            }

            composable(
                route = Screen.EditPrompt.route,
                arguments = listOf(navArgument("promptId") {
                    type = NavType.StringType
                    nullable = false
                })
            ) { backStackEntry ->
                val promptId = backStackEntry.arguments?.getString("promptId")
                if (promptId != null) {
                    AddPromptScreen(navController = navController, promptId = promptId)
                } else {
                    GlobalNavigator.popBackStack()
                }
            }
        }
    }
}
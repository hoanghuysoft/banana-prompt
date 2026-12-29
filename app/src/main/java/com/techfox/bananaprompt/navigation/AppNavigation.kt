package com.techfox.bananaprompt.navigation

import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.metadata
import androidx.navigation3.ui.LocalNavAnimatedContentScope
import androidx.navigation3.ui.NavDisplay
import com.techfox.bananaprompt.ui.screens.AddPromptScreen
import com.techfox.bananaprompt.ui.screens.HomeScreen
import com.techfox.bananaprompt.ui.screens.IngredientScreen
import com.techfox.bananaprompt.ui.screens.PromptDetailScreen
import com.techfox.bananaprompt.ui.screens.SearchScreen
import com.techfox.bananaprompt.ui.screens.SettingsScreen
import kotlinx.coroutines.flow.SharedFlow

@OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalSharedTransitionApi::class)
@Composable
fun AppNavHost(
    navigationState: NavigationState,
    navigator: Navigator,
    addIngredientEvents: SharedFlow<Unit>,
    isDualPaneWindow: Boolean,
    modifier: Modifier = Modifier
) {
    val listDetailStrategy = rememberListDetailSceneStrategy<NavKey>(isDualPaneWindow)

    if (isDualPaneWindow) {
        AppNavDisplayContent(
            navigationState = navigationState,
            navigator = navigator,
            addIngredientEvents = addIngredientEvents,
            listDetailStrategy = listDetailStrategy,
            sharedTransitionScope = null,
            modifier = modifier
        )
    } else {
        SharedTransitionLayout {
            AppNavDisplayContent(
                navigationState = navigationState,
                navigator = navigator,
                addIngredientEvents = addIngredientEvents,
                listDetailStrategy = listDetailStrategy,
                sharedTransitionScope = this,
                modifier = modifier
            )
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalSharedTransitionApi::class)
@Composable
private fun AppNavDisplayContent(
    navigationState: NavigationState,
    navigator: Navigator,
    addIngredientEvents: SharedFlow<Unit>,
    listDetailStrategy: ListDetailSceneStrategy<NavKey>,
    sharedTransitionScope: SharedTransitionScope?,
    modifier: Modifier = Modifier
) {
    val entryProvider = remember(navigator, addIngredientEvents, sharedTransitionScope) {
        entryProvider<NavKey> {
            entry<AppRoute.Home>(
                metadata = ListDetailScene.listPane()
            ) {
                HomeScreen(
                    onAddPromptClick = { navigator.navigate(AppRoute.AddPrompt) },
                    onPromptClick = { promptId -> navigator.openPromptDetail(promptId) },
                    sharedTransitionScope = sharedTransitionScope,
                    animatedVisibilityScope = if (sharedTransitionScope != null) {
                        LocalNavAnimatedContentScope.current
                    } else {
                        null
                    }
                )
            }

            entry<AppRoute.Search>(
                metadata = ListDetailScene.listPane()
            ) {
                SearchScreen(
                    onPromptClick = { promptId -> navigator.openPromptDetail(promptId) },
                    sharedTransitionScope = sharedTransitionScope,
                    animatedVisibilityScope = if (sharedTransitionScope != null) {
                        LocalNavAnimatedContentScope.current
                    } else {
                        null
                    }
                )
            }

            entry<AppRoute.Ingredient> {
                IngredientScreen(
                    addIngredientEvents = addIngredientEvents
                )
            }

            entry<AppRoute.Settings> {
                SettingsScreen()
            }

            entry<AppRoute.AddPrompt> {
                AddPromptScreen(
                    onNavigateBack = { navigator.goBack() }
                )
            }

            entry<AppRoute.PromptDetail>(
                metadata = metadata {
                    put(ListDetailScene.DetailKey, true)
                    put(NavDisplay.TransitionKey) {
                        fadeIn(animationSpec = tween(220, easing = FastOutSlowInEasing)) togetherWith
                            fadeOut(animationSpec = tween(220, easing = FastOutSlowInEasing))
                    }
                    put(NavDisplay.PopTransitionKey) {
                        fadeIn(animationSpec = tween(220, easing = FastOutSlowInEasing)) togetherWith
                            fadeOut(animationSpec = tween(220, easing = FastOutSlowInEasing))
                    }
                    put(NavDisplay.PredictivePopTransitionKey) {
                        fadeIn(animationSpec = tween(220, easing = FastOutSlowInEasing)) togetherWith
                            fadeOut(animationSpec = tween(220, easing = FastOutSlowInEasing))
                    }
                }
            ) { key ->
                PromptDetailScreen(
                    promptId = key.promptId,
                    onBackClick = { navigator.goBack() },
                    onEditClick = { promptId -> navigator.navigate(AppRoute.EditPrompt(promptId)) },
                    sharedTransitionScope = sharedTransitionScope,
                    animatedVisibilityScope = if (sharedTransitionScope != null) {
                        LocalNavAnimatedContentScope.current
                    } else {
                        null
                    }
                )
            }

            entry<AppRoute.EditPrompt> { key ->
                AddPromptScreen(
                    promptId = key.promptId,
                    onNavigateBack = { navigator.goBack() }
                )
            }
        }
    }

    NavDisplay(
        entries = navigationState.toEntries(entryProvider),
        onBack = { navigator.goBack() },
        sceneStrategies = remember(listDetailStrategy) { listOf(listDetailStrategy) },
        modifier = modifier,
        transitionSpec = {
            (slideInHorizontally(
                initialOffsetX = { it },
                animationSpec = tween(350, easing = FastOutSlowInEasing)
            ) + fadeIn(animationSpec = tween(250))) togetherWith
                (slideOutHorizontally(
                    targetOffsetX = { -it / 3 },
                    animationSpec = tween(350, easing = FastOutSlowInEasing)
                ) + fadeOut(animationSpec = tween(250)))
        },
        popTransitionSpec = {
            (slideInHorizontally(
                initialOffsetX = { -it / 3 },
                animationSpec = tween(350, easing = FastOutSlowInEasing)
            ) + fadeIn(animationSpec = tween(250))) togetherWith
                (slideOutHorizontally(
                    targetOffsetX = { it },
                    animationSpec = tween(350, easing = FastOutSlowInEasing)
                ) + fadeOut(animationSpec = tween(250)))
        },
        predictivePopTransitionSpec = {
            (slideInHorizontally(
                initialOffsetX = { -it / 3 },
                animationSpec = tween(350, easing = FastOutSlowInEasing)
            ) + fadeIn(animationSpec = tween(250))) togetherWith
                (slideOutHorizontally(
                    targetOffsetX = { it },
                    animationSpec = tween(350, easing = FastOutSlowInEasing)
                ) + fadeOut(animationSpec = tween(250)))
        }
    )
}

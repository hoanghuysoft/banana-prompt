package com.techfox.bananaprompt

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.annotation.DrawableRes
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.navigation3.runtime.NavKey
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.techfox.bananaprompt.navigation.AppNavHost
import com.techfox.bananaprompt.navigation.AppRoute
import com.techfox.bananaprompt.navigation.GlobalNavigator
import com.techfox.bananaprompt.navigation.NavigationEvent
import com.techfox.bananaprompt.navigation.Navigator
import com.techfox.bananaprompt.navigation.rememberNavigationState
import com.techfox.bananaprompt.ui.components.core.LiquidBottomTab
import com.techfox.bananaprompt.ui.components.core.LiquidBottomTabs
import com.techfox.bananaprompt.ui.components.core.LiquidCircleButton
import com.techfox.bananaprompt.ui.theme.BananaPromptTheme
import com.techfox.bananaprompt.ui.theme.isAppInDarkTheme
import kotlinx.coroutines.flow.MutableSharedFlow

private data class BottomNavItem(
    val label: String,
    @param:DrawableRes @get:DrawableRes val activeIcon: Int,
    @param:DrawableRes @get:DrawableRes val inactiveIcon: Int = activeIcon,
    val appRoute: AppRoute
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            BananaPromptTheme {
                val items = remember {
                    listOf(
                        BottomNavItem("Home", R.drawable.home, R.drawable.home_outline, AppRoute.Home),
                        BottomNavItem("Search", R.drawable.search, R.drawable.search, AppRoute.Search),
                        BottomNavItem("Ingredients", R.drawable.ingredient, R.drawable.ingredient_outline, AppRoute.Ingredient),
                        BottomNavItem("Settings", R.drawable.settings, R.drawable.settings_outline, AppRoute.Settings)
                    )
                }

                val topLevelRoutes = remember {
                    setOf<NavKey>(
                        AppRoute.Home,
                        AppRoute.Search,
                        AppRoute.Ingredient,
                        AppRoute.Settings
                    )
                }

                val navigationState = rememberNavigationState(
                    startRoute = AppRoute.Home,
                    topLevelRoutes = topLevelRoutes
                )
                val navigator = remember(navigationState) { Navigator(navigationState) }
                val addIngredientEvents = remember { MutableSharedFlow<Unit>(extraBufferCapacity = 1) }

                // GlobalNavigator listener identical to Cubu's navigation event architecture
                LaunchedEffect(navigator) {
                    GlobalNavigator.navigationEvents.collect { event ->
                        when (event) {
                            is NavigationEvent.NavigateTo -> {
                                navigator.navigate(event.route)
                            }
                            is NavigationEvent.ReplaceWith -> {
                                navigator.replaceWith(event.route)
                            }
                            is NavigationEvent.PopBackStack -> {
                                navigator.goBack()
                            }
                        }
                    }
                }

                val backgroundColor = MaterialTheme.colorScheme.background

                val backdrop = rememberLayerBackdrop {
                    drawRect(backgroundColor)
                    drawContent()
                }

                val windowWidthDp = with(LocalDensity.current) {
                    LocalWindowInfo.current.containerSize.width.toDp()
                }
                val isDualPaneWindow = windowWidthDp >= 600.dp

                val currentRoute = navigationState.currentRoute
                val isDualPaneDetailVisible = isDualPaneWindow &&
                    currentRoute is AppRoute.PromptDetail &&
                    (navigationState.topLevelRoute == AppRoute.Home || navigationState.topLevelRoute == AppRoute.Search)
                val isNavigationVisible = currentRoute in topLevelRoutes || isDualPaneDetailVisible

                var selectedTabIndex by remember {
                    mutableIntStateOf(
                        items.indexOfFirst { it.appRoute == navigationState.topLevelRoute }.coerceAtLeast(0)
                    )
                }

                LaunchedEffect(navigationState.topLevelRoute) {
                    val routeIndex = items.indexOfFirst { it.appRoute == navigationState.topLevelRoute }
                    if (routeIndex >= 0 && routeIndex != selectedTabIndex) {
                        selectedTabIndex = routeIndex
                    }
                }

                val isDark = isAppInDarkTheme()
                val activeColor = if (isDark) Color.White else Color.Black
                val inactiveColor = if (isDark) Color.White.copy(alpha = 0.55f) else Color.Black.copy(alpha = 0.55f)

                val onTabSelect: (Int) -> Unit = { index ->
                    if (index in items.indices) {
                        selectedTabIndex = index
                        val targetRoute = items[index].appRoute
                        if (navigationState.topLevelRoute != targetRoute) {
                            navigator.navigate(targetRoute)
                        }
                    }
                }

                val navBarTranslationY = if (!isNavigationVisible) 140.dp else 0.dp
                val animatedNavBarTranslationY by animateDpAsState(
                    targetValue = navBarTranslationY,
                    animationSpec = spring(dampingRatio = 0.82f, stiffness = 280f),
                    label = "NavBarTranslation"
                )
                val isBottomBarRendered by remember {
                    derivedStateOf { isNavigationVisible || animatedNavBarTranslationY < 138.dp }
                }

                Scaffold(
                    containerColor = backgroundColor,
                    bottomBar = {
                        if (isBottomBarRendered) {
                            val navBarModifier = Modifier.graphicsLayer {
                                translationY = animatedNavBarTranslationY.toPx()
                            }

                            Box(
                                modifier = Modifier.fillMaxWidth(),
                                contentAlignment = Alignment.Center
                            ) {
                                Row(
                                    modifier = navBarModifier
                                        .widthIn(max = 460.dp)
                                        .fillMaxWidth()
                                        .navigationBarsPadding()
                                        .padding(horizontal = 16.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    LiquidBottomTabs(
                                        selectedTabIndex = { selectedTabIndex },
                                        onTabSelected = onTabSelect,
                                        backdrop = backdrop,
                                        tabsCount = items.size,
                                        modifier = Modifier.weight(1f),
                                        blurIntensity = 8f
                                    ) {
                                        items.forEachIndexed { index, tab ->
                                            val selected = selectedTabIndex == index
                                            val tabColor = if (selected) activeColor else inactiveColor
                                            LiquidBottomTab(
                                                onClick = { onTabSelect(index) }
                                            ) {
                                                val iconRes = if (selected) tab.activeIcon else tab.inactiveIcon
                                                Icon(
                                                    painter = painterResource(id = iconRes),
                                                    contentDescription = tab.label,
                                                    modifier = Modifier.size(20.dp),
                                                    tint = tabColor
                                                )
                                                Text(
                                                    text = tab.label,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = tabColor
                                                )
                                            }
                                        }
                                    }

                                    val circleTabColor = if (isDark) Color.White else Color.Black
                                    LiquidCircleButton(
                                        onClick = {
                                            if (currentRoute == AppRoute.Ingredient) {
                                                addIngredientEvents.tryEmit(Unit)
                                            } else {
                                                navigator.navigate(AppRoute.AddPrompt)
                                            }
                                        },
                                        backdrop = backdrop,
                                        size = 64.dp
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Add,
                                            contentDescription = "Add Prompt",
                                            tint = circleTabColor,
                                            modifier = Modifier.size(26.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(backgroundColor)
                            .then(if (isBottomBarRendered) Modifier.layerBackdrop(backdrop) else Modifier)
                    ) {
                        AppNavHost(
                            navigationState = navigationState,
                            navigator = navigator,
                            addIngredientEvents = addIngredientEvents,
                            isDualPaneWindow = isDualPaneWindow,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
            }
        }
    }
}

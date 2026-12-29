package com.techfox.bananaprompt

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.annotation.DrawableRes
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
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
import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation3.runtime.NavKey
import com.techfox.bananaprompt.navigation.AppNavHost
import com.techfox.bananaprompt.navigation.AppRoute
import com.techfox.bananaprompt.navigation.GlobalNavigator
import com.techfox.bananaprompt.navigation.NavigationEvent
import com.techfox.bananaprompt.navigation.Navigator
import com.techfox.bananaprompt.navigation.rememberNavigationState
import com.techfox.bananaprompt.ui.theme.BananaPromptTheme
import com.techfox.bananaprompt.ui.theme.isAppInDarkTheme
import dev.liquiddroid.compose.GlassSettings
import dev.liquiddroid.compose.LiquidDroidApp
import dev.liquiddroid.compose.LiquidIconButton
import dev.liquiddroid.compose.material3.NavigationBar
import dev.liquiddroid.compose.material3.NavigationBarItem
import dev.liquiddroid.compose.material3.Scaffold
import dev.liquiddroid.liquid.GlassAppearance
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
                val isDark = isAppInDarkTheme()
                val glassSettings = remember(isDark) {
                    GlassSettings(
                        appearance = if (isDark) GlassAppearance.Dark else GlassAppearance.Light
                    )
                }
                LiquidDroidApp(
                    settings = glassSettings,
                    preserveMaterialTheme = true
                ) {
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
                                            .widthIn(max = 560.dp)
                                            .fillMaxWidth()
                                            .navigationBarsPadding()
                                            .padding(end = 16.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        NavigationBar(
                                            modifier = Modifier.weight(1f),
                                            windowInsets = WindowInsets(0)
                                        ) {
                                            items.forEachIndexed { index, tab ->
                                                val selected = selectedTabIndex == index
                                                val iconRes = if (selected) tab.activeIcon else tab.inactiveIcon
                                                NavigationBarItem(
                                                    selected = selected,
                                                    onClick = { onTabSelect(index) },
                                                    icon = {
                                                        Icon(
                                                            painter = painterResource(id = iconRes),
                                                            contentDescription = tab.label,
                                                            modifier = Modifier.size(20.dp)
                                                        )
                                                    },
                                                    label = {
                                                        Text(
                                                            text = tab.label,
                                                            style = MaterialTheme.typography.labelSmall,
                                                            maxLines = 1,
                                                            softWrap = false,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                    }
                                                )
                                            }
                                        }

                                        LiquidIconButton(
                                            onClick = {
                                                if (currentRoute == AppRoute.Ingredient) {
                                                    addIngredientEvents.tryEmit(Unit)
                                                } else {
                                                    navigator.navigate(AppRoute.AddPrompt)
                                                }
                                            },
                                            size = 62.dp,
                                            prominent = false
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Add,
                                                contentDescription = if (currentRoute == AppRoute.Ingredient) "Add Ingredient" else "Add Prompt",
                                                modifier = Modifier.size(26.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    ) { _ ->
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(backgroundColor)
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
}

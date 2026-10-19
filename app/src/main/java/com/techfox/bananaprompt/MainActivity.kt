package com.techfox.bananaprompt

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.graphics.res.rememberAnimatedVectorPainter
import androidx.compose.animation.graphics.vector.AnimatedImageVector
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.techfox.bananaprompt.navigation.AppNavHost
import com.techfox.bananaprompt.navigation.AppRoute
import com.techfox.bananaprompt.navigation.GlobalNavigator
import com.techfox.bananaprompt.navigation.NavigationEvent
import com.techfox.bananaprompt.navigation.Screen
import com.techfox.bananaprompt.navigation.toRouteString
import com.techfox.bananaprompt.ui.components.core.LiquidBottomTab
import com.techfox.bananaprompt.ui.components.core.LiquidBottomTabs
import com.techfox.bananaprompt.ui.components.core.LiquidCircleButton
import com.techfox.bananaprompt.ui.theme.BananaPromptTheme
import com.techfox.bananaprompt.ui.theme.isAppInDarkTheme

private data class BottomNavItem(
    val label: String,
    val icon: Any,
    val route: String,
    val appRoute: AppRoute
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            BananaPromptTheme {
                val navController = rememberNavController()

                val items = remember {
                    listOf(
                        BottomNavItem("Home", R.drawable.home, Screen.Home.route, AppRoute.Home),
                        BottomNavItem("Search", R.drawable.search, Screen.Search.route, AppRoute.Search),
                        BottomNavItem("Ingredients", R.drawable.opened_folder, Screen.Ingredient.route, AppRoute.Ingredient),
                        BottomNavItem("Settings", R.drawable.settings, Screen.Settings.route, AppRoute.Settings)
                    )
                }

                val topLevelRoutes = remember {
                    setOf(
                        Screen.Home.route,
                        Screen.Search.route,
                        Screen.Ingredient.route,
                        Screen.Settings.route
                    )
                }

                // GlobalNavigator listener identical to Cubu's navigation event architecture
                LaunchedEffect(navController) {
                    GlobalNavigator.navigationEvents.collect { event ->
                        when (event) {
                            is NavigationEvent.NavigateTo -> {
                                navController.navigate(event.route.toRouteString())
                            }
                            is NavigationEvent.ReplaceWith -> {
                                val currentRoute = navController.currentBackStackEntry?.destination?.route
                                if (currentRoute != null) {
                                    navController.navigate(event.route.toRouteString()) {
                                        popUpTo(currentRoute) {
                                            inclusive = true
                                        }
                                    }
                                } else {
                                    navController.navigate(event.route.toRouteString())
                                }
                            }
                            is NavigationEvent.PopBackStack -> {
                                navController.popBackStack()
                            }
                        }
                    }
                }

                val backgroundColor = MaterialTheme.colorScheme.background

                val backdrop = rememberLayerBackdrop {
                    drawRect(backgroundColor)
                    drawContent()
                }

                val navBackStackEntry by navController.currentBackStackEntryAsState()
                val currentRoute = navBackStackEntry?.destination?.route
                val isNavigationVisible = currentRoute in topLevelRoutes

                var selectedTabIndex by remember {
                    mutableIntStateOf(
                        items.indexOfFirst { it.route == currentRoute }.coerceAtLeast(0)
                    )
                }

                LaunchedEffect(currentRoute) {
                    val routeIndex = items.indexOfFirst { it.route == currentRoute }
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
                        val targetRoute = items[index].route
                        if (currentRoute != targetRoute) {
                            navController.navigate(targetRoute) {
                                popUpTo(navController.graph.startDestinationId) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }
                    }
                }

                Scaffold(
                    containerColor = backgroundColor,
                    bottomBar = {
                        val navBarTranslationY = if (!isNavigationVisible) 140.dp else 0.dp
                        val animatedNavBarTranslationY by animateDpAsState(
                            targetValue = navBarTranslationY,
                            animationSpec = spring(dampingRatio = 0.82f, stiffness = 280f),
                            label = "NavBarTranslation"
                        )

                        val navBarModifier = Modifier.graphicsLayer {
                            translationY = animatedNavBarTranslationY.toPx()
                        }

                        Row(
                            modifier = navBarModifier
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
                                        when (val icon = tab.icon) {
                                            is Int -> {
                                                Icon(
                                                    painter = painterResource(id = icon),
                                                    contentDescription = tab.label,
                                                    modifier = Modifier.size(20.dp),
                                                    tint = tabColor
                                                )
                                            }
                                            is ImageVector -> {
                                                Icon(
                                                    imageVector = icon,
                                                    contentDescription = tab.label,
                                                    modifier = Modifier.size(20.dp),
                                                    tint = tabColor
                                                )
                                            }
                                            is AnimatedImageVector -> {
                                                Icon(
                                                    painter = rememberAnimatedVectorPainter(icon, atEnd = selected),
                                                    contentDescription = tab.label,
                                                    modifier = Modifier.size(20.dp),
                                                    tint = tabColor
                                                )
                                            }
                                        }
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
                                    if (currentRoute == Screen.Ingredient.route) {
                                        navController.currentBackStackEntry?.savedStateHandle?.set("showAddIngredient", true)
                                    } else {
                                        GlobalNavigator.navigateTo(AppRoute.AddPrompt)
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
                ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(backgroundColor)
                            .layerBackdrop(backdrop)
                    ) {
                        AppNavHost(
                            navController = navController,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
            }
        }
    }
}

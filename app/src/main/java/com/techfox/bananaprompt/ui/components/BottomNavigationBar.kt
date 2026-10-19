package com.techfox.bananaprompt.ui.components

import androidx.compose.animation.graphics.ExperimentalAnimationGraphicsApi
import androidx.compose.animation.graphics.res.rememberAnimatedVectorPainter
import androidx.compose.animation.graphics.vector.AnimatedImageVector
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation.NavController
import androidx.navigation.compose.currentBackStackEntryAsState
import com.techfox.bananaprompt.R
import com.techfox.bananaprompt.navigation.Screen

data class BottomNavItem(
    val label: String,
    val icon: Any,
    val screen: Screen
)

@OptIn(ExperimentalAnimationGraphicsApi::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun AppBottomNavigationBar(navController: NavController) {
    val items = listOf(
        BottomNavItem("Home", R.drawable.avd_home_transition, Screen.Home),
        BottomNavItem("Search", Icons.Filled.Search, Screen.Search),
        BottomNavItem("Ingredients", Icons.Filled.Image, Screen.Ingredient),
        BottomNavItem("Settings", R.drawable.avd_settings_transition, Screen.Settings)
    )

    // You can also use HorizontalFloatingToolbar here for a more "Expressive" floating look
    // But strictly speaking, NavigationBar is still the standard for main tabs.
    NavigationBar {
        val navBackStackEntry by navController.currentBackStackEntryAsState()
        val currentRoute = navBackStackEntry?.destination?.route

        items.forEach { item ->
            val isSelected = currentRoute == item.screen.route

            NavigationBarItem(
                icon = {
                    if (item.icon is Int) {
                        Icon(
                            painter = painterResource(id = item.icon),
                            contentDescription = item.label
                        )
                    } else if (item.icon is ImageVector) {
                        Icon(
                            imageVector = item.icon,
                            contentDescription = item.label
                        )
                    } else if (item.icon is AnimatedImageVector) {
                        Icon(
                            painter = rememberAnimatedVectorPainter(item.icon, atEnd = isSelected),
                            contentDescription = item.label
                        )
                    }
                },
                label = {
                    Text(
                        text = item.label,
                        style = MaterialTheme.typography.labelSmall
                    )
                },
                selected = isSelected,
                onClick = {
                    if (currentRoute != item.screen.route) {
                        navController.navigate(item.screen.route) {
                            popUpTo(navController.graph.startDestinationId) {
                                saveState = true
                            }
                            launchSingleTop = true
                            restoreState = true
                        }
                    }
                }
            )
        }
    }
}
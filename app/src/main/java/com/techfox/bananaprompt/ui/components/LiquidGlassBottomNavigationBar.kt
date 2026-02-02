package com.techfox.bananaprompt.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.graphics.ExperimentalAnimationGraphicsApi
import androidx.compose.animation.graphics.res.animatedVectorResource
import androidx.compose.animation.graphics.res.rememberAnimatedVectorPainter
import androidx.compose.animation.graphics.vector.AnimatedImageVector
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import androidx.navigation.NavController
import androidx.navigation.compose.currentBackStackEntryAsState
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy
import com.kyant.shapes.Capsule
import com.techfox.bananaprompt.R
import com.techfox.bananaprompt.navigation.Screen
import kotlinx.coroutines.launch

data class LiquidBottomNavItem(
    val label: String,
    val icon: Any,
    val screen: Screen
)

/**
 * A Liquid Glass styled bottom navigation bar using the Kyant0 Backdrop library.
 * This creates a beautiful glass morphism effect with lens distortion and blur.
 *
 * @param navController The navigation controller to handle navigation
 * @param backdrop The backdrop from the parent composable for the glass effect
 * @param modifier Optional modifier for the composable
 */
@OptIn(ExperimentalAnimationGraphicsApi::class)
@Composable
fun LiquidGlassBottomNavigationBar(
    navController: NavController,
    backdrop: Backdrop,
    modifier: Modifier = Modifier
) {
    val isLightTheme = !isSystemInDarkTheme()
    val containerColor = if (isLightTheme) {
        Color(0xFFFAFAFA).copy(alpha = 0.4f)
    } else {
        Color(0xFF121212).copy(alpha = 0.4f)
    }
    val accentColor = if (isLightTheme) {
        Color(0xFF0088FF)
    } else {
        Color(0xFF0091FF)
    }

    val items = listOf(
        LiquidBottomNavItem("Home", R.drawable.avd_home_transition, Screen.Home),
        LiquidBottomNavItem("Search", Icons.Filled.Search, Screen.Search),
        LiquidBottomNavItem("Gallery", Icons.Filled.Image, Screen.Gallery),
        LiquidBottomNavItem("Settings", R.drawable.avd_settings_transition, Screen.Settings)
    )

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    BoxWithConstraints(
        modifier = modifier
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier
                .drawBackdrop(
                    backdrop = backdrop,
                    shape = { Capsule },
                    effects = {
                        vibrancy()
                        blur(8f.dp.toPx())
                        lens(24f.dp.toPx(), 24f.dp.toPx())
                    },
                    onDrawSurface = { drawRect(containerColor) }
                )
                .height(64.dp)
                .fillMaxWidth()
                .padding(horizontal = 8.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            items.forEach { item ->
                val isSelected = currentRoute == item.screen.route
                
                LiquidGlassNavItem(
                    item = item,
                    isSelected = isSelected,
                    accentColor = accentColor,
                    backdrop = backdrop,
                    containerColor = containerColor,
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
}

@OptIn(ExperimentalAnimationGraphicsApi::class)
@Composable
private fun RowScope.LiquidGlassNavItem(
    item: LiquidBottomNavItem,
    isSelected: Boolean,
    accentColor: Color,
    backdrop: Backdrop,
    containerColor: Color,
    onClick: () -> Unit
) {
    val animationScope = rememberCoroutineScope()
    val pressAnimation = remember { Animatable(0f) }
    val isLightTheme = !isSystemInDarkTheme()
    val selectedContainerColor = if (isLightTheme) {
        Color.Black.copy(alpha = 0.1f)
    } else {
        Color.White.copy(alpha = 0.1f)
    }

    Box(
        modifier = Modifier
            .weight(1f)
            .fillMaxHeight()
            .padding(4.dp)
            .graphicsLayer {
                val progress = pressAnimation.value
                val scale = lerp(1f, 0.9f, progress)
                scaleX = scale
                scaleY = scale
            }
            .then(
                if (isSelected) {
                    Modifier.drawBackdrop(
                        backdrop = backdrop,
                        shape = { Capsule },
                        effects = {
                            val progress = pressAnimation.value
                            lens(
                                10f.dp.toPx() * (1f - progress * 0.5f),
                                14f.dp.toPx() * (1f - progress * 0.5f),
                            )
                        },
                        onDrawSurface = {
                            drawRect(selectedContainerColor)
                        }
                    )
                } else {
                    Modifier
                }
            )
            .pointerInput(animationScope) {
                val animationSpec = spring<Float>(0.5f, 300f, 0.001f)
                awaitEachGesture {
                    // Press
                    awaitFirstDown()
                    animationScope.launch {
                        pressAnimation.animateTo(1f, animationSpec)
                    }
                    // Release
                    waitForUpOrCancellation()
                    onClick()
                    animationScope.launch {
                        pressAnimation.animateTo(0f, animationSpec)
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            val iconTint = if (isSelected) accentColor else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
            
            when (val icon = item.icon) {
                is Int -> {
                    val image = AnimatedImageVector.animatedVectorResource(icon)
                    Icon(
                        painter = rememberAnimatedVectorPainter(image, atEnd = isSelected),
                        contentDescription = item.label,
                        modifier = Modifier.size(24.dp),
                        tint = iconTint
                    )
                }
                is ImageVector -> {
                    Icon(
                        imageVector = icon,
                        contentDescription = item.label,
                        modifier = Modifier.size(24.dp),
                        tint = iconTint
                    )
                }
            }
            
            Text(
                text = item.label,
                style = MaterialTheme.typography.labelSmall,
                color = if (isSelected) accentColor else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
            )
        }
    }
}

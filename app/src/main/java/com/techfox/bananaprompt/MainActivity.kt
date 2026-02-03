package com.techfox.bananaprompt

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy
import com.techfox.bananaprompt.navigation.AppNavHost
import com.techfox.bananaprompt.navigation.Screen
import com.techfox.bananaprompt.ui.components.LiquidGlassBottomNavigationBar
import com.techfox.bananaprompt.ui.components.liquidglass.LocalBackdrop
import com.techfox.bananaprompt.ui.theme.BananaPromptTheme
import kotlinx.coroutines.launch
import androidx.compose.runtime.CompositionLocalProvider

@ExperimentalMaterial3ExpressiveApi
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            BananaPromptTheme {
                val navController = rememberNavController()
                var isNavigationVisible by remember { mutableStateOf(true) }
                
                // Use pure black background for dark mode, white for light mode
                val isDarkTheme = isSystemInDarkTheme()
                val backgroundColor = if (isDarkTheme) Color.Black else Color.White
                
                // Create the backdrop with background color for proper glass effect
                val backdrop = rememberLayerBackdrop {
                    drawRect(backgroundColor)
                    drawContent()
                }
                
                // Check if we're on Home screen for FAB visibility
                val navBackStackEntry by navController.currentBackStackEntryAsState()
                val currentRoute = navBackStackEntry?.destination?.route
                val isOnHomeScreen = currentRoute == Screen.Home.route

                Box(modifier = Modifier.fillMaxSize()) {
                    // Provide backdrop via CompositionLocal for glass effects across the app
                    CompositionLocalProvider(LocalBackdrop provides backdrop) {
                    // Background layer to prevent white flash during transitions
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(backgroundColor)
                    )
                    
                    // Main content with layerBackdrop modifier for glass effect
                    AppNavHost(
                        navController = navController,
                        modifier = Modifier
                            .fillMaxSize()
                            .background(backgroundColor)
                            .layerBackdrop(backdrop),
                        onNavigationVisibilityChanged = { isVisible ->
                            isNavigationVisible = isVisible
                        }
                    )
                    
                    // Bottom navigation row with FAB
                    AnimatedVisibility(
                        visible = isNavigationVisible,
                        modifier = Modifier.align(Alignment.BottomCenter),
                        enter = slideInVertically(initialOffsetY = { it }),
                        exit = slideOutVertically(targetOffsetY = { it })
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .navigationBarsPadding()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            // Liquid Glass Bottom Navigation Bar
                            LiquidGlassBottomNavigationBar(
                                navController = navController,
                                backdrop = backdrop,
                                modifier = Modifier.weight(1f)
                            )
                            
                            // Liquid Glass FAB - only visible on Home screen
                            AnimatedVisibility(
                                visible = isOnHomeScreen,
                                enter = expandHorizontally(
                                    expandFrom = Alignment.Start,
                                    animationSpec = spring(
                                        dampingRatio = Spring.DampingRatioMediumBouncy,
                                        stiffness = Spring.StiffnessMediumLow
                                    )
                                ) + fadeIn(
                                    animationSpec = tween(200)
                                ) + scaleIn(
                                    initialScale = 0.6f,
                                    animationSpec = spring(
                                        dampingRatio = Spring.DampingRatioMediumBouncy,
                                        stiffness = Spring.StiffnessMedium
                                    )
                                ),
                                exit = shrinkHorizontally(
                                    shrinkTowards = Alignment.Start,
                                    animationSpec = spring(
                                        dampingRatio = Spring.DampingRatioNoBouncy,
                                        stiffness = Spring.StiffnessMediumLow
                                    )
                                ) + fadeOut(
                                    animationSpec = tween(150)
                                ) + scaleOut(
                                    targetScale = 0.6f,
                                    animationSpec = tween(150)
                                )
                            ) {
                                // Wrap FAB in a Box that doesn't clip during scale animation
                                Box(
                                    modifier = Modifier
                                        .graphicsLayer { clip = false }
                                        .padding(8.dp)  // Extra padding for scale overflow
                                ) {
                                    LiquidGlassFAB(
                                        backdrop = backdrop,
                                        onClick = {
                                            navController.navigate(Screen.AddPrompt.route)
                                        }
                                    )
                                }
                            }
                        }
                    }
                    }  // End CompositionLocalProvider
                }
            }
        }
    }
}

@Composable
fun LiquidGlassFAB(
    backdrop: Backdrop,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isLightTheme = !isSystemInDarkTheme()
    val animationScope = rememberCoroutineScope()
    val progressAnimation = remember { Animatable(0f) }

    Box(
        modifier = modifier
            .size(56.dp)
            .drawBackdrop(
                backdrop = backdrop,
                shape = { CircleShape },
                effects = {
                    vibrancy()
                    blur(4f.dp.toPx())
                    lens(16f.dp.toPx(), 32f.dp.toPx())
                },
                layerBlock = {
                    clip = false  // Prevent clipping during scale animation
                    val progress = progressAnimation.value
                    val maxScale = (size.width + 16f.dp.toPx()) / size.width
                    val scale = lerp(1f, maxScale, progress)
                    scaleX = scale
                    scaleY = scale
                },
                onDrawSurface = { 
                    drawRect(
                        if (isLightTheme) Color.White.copy(alpha = 0.5f)
                        else Color.White.copy(alpha = 0.3f)
                    ) 
                }
            )
            .clickable(interactionSource = null, indication = null, onClick = onClick)
            .pointerInput(animationScope) {
                val animationSpec = spring(0.5f, 300f, 0.001f)
                awaitEachGesture {
                    // press
                    awaitFirstDown()
                    animationScope.launch {
                        progressAnimation.animateTo(1f, animationSpec)
                    }

                    // release
                    waitForUpOrCancellation()
                    animationScope.launch {
                        progressAnimation.animateTo(0f, animationSpec)
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Filled.Add,
            contentDescription = "Add Prompt",
            tint = if (isLightTheme) Color(0xFF0088FF) else Color(0xFF0091FF),
            modifier = Modifier.size(28.dp)
        )
    }
}

package com.techfox.bananaprompt

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.navigation.compose.rememberNavController
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.techfox.bananaprompt.navigation.AppNavHost
import com.techfox.bananaprompt.ui.components.LiquidGlassBottomNavigationBar
import com.techfox.bananaprompt.ui.theme.BananaPromptTheme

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
                
                // Get background color based on theme
                val isLightTheme = !isSystemInDarkTheme()
                val backgroundColor = if (isLightTheme) Color.White else Color(0xFF121212)
                
                // Create the backdrop with background color for proper glass effect
                val backdrop = rememberLayerBackdrop {
                    drawRect(backgroundColor)
                    drawContent()
                }

                Box(modifier = Modifier.fillMaxSize()) {
                    // Main content with layerBackdrop modifier for glass effect
                    AppNavHost(
                        navController = navController,
                        modifier = Modifier
                            .fillMaxSize()
                            .layerBackdrop(backdrop),
                        onNavigationVisibilityChanged = { isVisible ->
                            isNavigationVisible = isVisible
                        }
                    )
                    
                    // Liquid Glass Bottom Navigation Bar
                    AnimatedVisibility(
                        visible = isNavigationVisible,
                        modifier = Modifier.align(Alignment.BottomCenter),
                        enter = slideInVertically(initialOffsetY = { it }),
                        exit = slideOutVertically(targetOffsetY = { it })
                    ) {
                        LiquidGlassBottomNavigationBar(
                            navController = navController,
                            backdrop = backdrop
                        )
                    }
                }
            }
        }
    }
}
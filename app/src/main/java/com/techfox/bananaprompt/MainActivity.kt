package com.techfox.bananaprompt

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation.compose.rememberNavController
import com.techfox.bananaprompt.navigation.AppNavHost
import com.techfox.bananaprompt.ui.components.AppBottomNavigationBar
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
                Scaffold(
                    bottomBar = {
                        AnimatedVisibility(
                            visible = isNavigationVisible,
                            enter = slideInVertically(initialOffsetY = { it }), // Slides in from bottom
                            exit = slideOutVertically(targetOffsetY = { it })  // Slides out to bottom
                        ) {
                            AppBottomNavigationBar(navController = navController)
                        }
                    },
                    contentWindowInsets = WindowInsets(top = 0.dp),
                ) { innerPadding ->
                    AppNavHost(
                        navController = navController,
                        modifier = Modifier.padding(innerPadding),
                        onNavigationVisibilityChanged = { isVisible ->
                            isNavigationVisible = isVisible
                        }
                    )
                }
            }
        }
    }
}
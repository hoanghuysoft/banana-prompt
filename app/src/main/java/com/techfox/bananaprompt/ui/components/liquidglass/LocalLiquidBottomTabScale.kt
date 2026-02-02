package com.techfox.bananaprompt.ui.components.liquidglass

import androidx.compose.runtime.compositionLocalOf

/**
 * Composition local providing the current scale factor for liquid bottom tab items.
 * Used to scale tab content based on press state.
 */
val LocalLiquidBottomTabScale = compositionLocalOf { { 1f } }

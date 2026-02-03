package com.techfox.bananaprompt.ui.components.liquidglass

import androidx.compose.runtime.compositionLocalOf
import com.kyant.backdrop.Backdrop

/**
 * CompositionLocal for providing Backdrop to child composables.
 * This allows LiquidButton and other glass components to access the backdrop
 * without explicitly passing it through the composition.
 */
val LocalBackdrop = compositionLocalOf<Backdrop?> { null }

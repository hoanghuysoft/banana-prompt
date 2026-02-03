package com.techfox.bananaprompt.ui.components.liquidglass

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.colorControls
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.highlight.Highlight
import com.kyant.shapes.Capsule
import com.kyant.shapes.RoundedRectangle

/**
 * A liquid glass styled dialog with interactive highlight effects.
 *
 * @param onDismissRequest Called when the dialog should be dismissed
 * @param backdrop The backdrop to use for the glass effect
 * @param title The title text to display
 * @param text The body text to display
 * @param confirmText The text for the confirm button (null to hide)
 * @param dismissText The text for the dismiss button (null to hide)
 * @param onConfirm Called when the confirm button is clicked
 * @param onDismiss Called when the dismiss button is clicked
 * @param confirmEnabled Whether the confirm button is enabled
 * @param accentColor The accent color for the confirm button
 */
@Composable
fun LiquidGlassDialog(
    onDismissRequest: () -> Unit,
    backdrop: Backdrop,
    title: String,
    text: String,
    confirmText: String? = "Confirm",
    dismissText: String? = "Cancel",
    onConfirm: () -> Unit = {},
    onDismiss: () -> Unit = onDismissRequest,
    confirmEnabled: Boolean = true,
    accentColor: Color = Color.Unspecified,
    modifier: Modifier = Modifier
) {
    val isLightTheme = !isSystemInDarkTheme()
    val contentColor = if (isLightTheme) Color.Black else Color.White
    val defaultAccentColor =
        if (isLightTheme) Color(0xFF0088FF)
        else Color(0xFF0091FF)
    val finalAccentColor = if (accentColor == Color.Unspecified) defaultAccentColor else accentColor
    val containerColor =
        if (isLightTheme) Color(0xFFFAFAFA).copy(0.6f)
        else Color(0xFF121212).copy(0.4f)
    val dimColor =
        if (isLightTheme) Color(0xFF29293A).copy(0.23f)
        else Color(0xFF121212).copy(0.56f)
    val scope = rememberCoroutineScope()
    
    // Interactive highlight for confirm button
    val confirmHighlight = InteractiveHighlight(scope)
    // Interactive highlight for cancel button
    val cancelHighlight = InteractiveHighlight(scope)

    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(
            dismissOnBackPress = true,
            dismissOnClickOutside = true,
            usePlatformDefaultWidth = false
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawWithContent {
                    drawContent()
                    drawRect(dimColor)
                }
                .clickable(
                    interactionSource = null,
                    indication = null
                ) { onDismissRequest() },
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier
                    .padding(40.dp)
                    .clickable(
                        interactionSource = null,
                        indication = null
                    ) { /* Prevent click through */ }
                    .drawBackdrop(
                        backdrop = backdrop,
                        shape = { RoundedRectangle(48f.dp) },
                        effects = {
                            colorControls(
                                brightness = if (isLightTheme) 0.2f else 0f,
                                saturation = 1.5f
                            )
                            blur(if (isLightTheme) 16f.dp.toPx() else 8f.dp.toPx())
                            lens(24f.dp.toPx(), 48f.dp.toPx(), depthEffect = true)
                        },
                        highlight = { Highlight.Plain },
                        onDrawSurface = { drawRect(containerColor) }
                    )
                    .fillMaxWidth()
            ) {
                BasicText(
                    title,
                    Modifier.padding(28.dp, 24.dp, 28.dp, 12.dp),
                    style = TextStyle(contentColor, 24.sp, FontWeight.Medium)
                )

                BasicText(
                    text,
                    Modifier
                        .then(
                            if (isLightTheme) {
                                Modifier
                            } else {
                                Modifier.graphicsLayer(blendMode = BlendMode.Plus)
                            }
                        )
                        .padding(24.dp, 12.dp, 24.dp, 12.dp),
                    style = TextStyle(contentColor.copy(0.68f), 15.sp)
                )

                Row(
                    Modifier
                        .padding(24.dp, 12.dp, 24.dp, 24.dp)
                        .fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Cancel button
                    if (dismissText != null) {
                        Row(
                            Modifier
                                .clip(Capsule)
                                .background(containerColor.copy(0.2f))
                                .clickable { onDismiss() }
                                .then(cancelHighlight.modifier)
                                .then(cancelHighlight.gestureModifier)
                                .height(48.dp)
                                .weight(1f)
                                .padding(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            BasicText(
                                dismissText,
                                style = TextStyle(contentColor, 16.sp)
                            )
                        }
                    }

                    // Confirm button
                    if (confirmText != null && confirmEnabled) {
                        Row(
                            Modifier
                                .clip(Capsule)
                                .background(finalAccentColor)
                                .clickable { onConfirm() }
                                .then(confirmHighlight.modifier)
                                .then(confirmHighlight.gestureModifier)
                                .height(48.dp)
                                .weight(1f)
                                .padding(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            BasicText(
                                confirmText,
                                style = TextStyle(Color.White, 16.sp)
                            )
                        }
                    }
                }
            }
        }
    }
}

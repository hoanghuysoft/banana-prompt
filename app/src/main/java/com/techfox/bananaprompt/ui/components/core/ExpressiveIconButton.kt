package com.techfox.bananaprompt.ui.components.core

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.liquiddroid.compose.GlassButtonSize
import dev.liquiddroid.compose.LiquidButton
import dev.liquiddroid.compose.LiquidIconButton
import dev.liquiddroid.liquid.ButtonStyle

@Composable
fun ExpressiveIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector,
    contentDescription: String?,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerHigh,
    contentColor: Color = MaterialTheme.colorScheme.onSurface,
    size: Dp = 44.dp
) {
    val prominent = containerColor == MaterialTheme.colorScheme.primary
    LiquidIconButton(
        onClick = onClick,
        modifier = modifier,
        size = size,
        prominent = prominent
    ) {
        val tint = if (prominent) MaterialTheme.colorScheme.onPrimary else contentColor
        CompositionLocalProvider(LocalContentColor provides tint) {
            Icon(icon, contentDescription = contentDescription)
        }
    }
}

@Suppress("UNUSED_PARAMETER")
@Composable
fun ExpressiveButton(
    onClick: () -> Unit,
    text: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    containerColor: Color = MaterialTheme.colorScheme.primary,
    contentColor: Color = MaterialTheme.colorScheme.onPrimary,
    enabled: Boolean = true,
    height: Dp = 44.dp,
    contentPadding: PaddingValues = PaddingValues(horizontal = 20.dp, vertical = 10.dp)
) {
    val style = when (containerColor) {
        MaterialTheme.colorScheme.errorContainer -> ButtonStyle.Destructive
        MaterialTheme.colorScheme.surfaceContainerHigh -> ButtonStyle.Regular
        else -> ButtonStyle.Prominent
    }
    LiquidButton(
        onClick = onClick,
        modifier = modifier.height(height),
        style = style,
        size = GlassButtonSize.Medium,
        enabled = enabled
    ) {
        val tint = if (style == ButtonStyle.Prominent) {
            MaterialTheme.colorScheme.onPrimary
        } else {
            LocalContentColor.current
        }
        CompositionLocalProvider(LocalContentColor provides tint) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.size(8.dp))
            }
            Text(
                text = text,
                fontWeight = FontWeight.SemiBold,
                style = MaterialTheme.typography.labelLarge
            )
        }
    }
}
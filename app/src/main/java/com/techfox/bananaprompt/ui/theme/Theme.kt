package com.techfox.bananaprompt.ui.theme

import android.content.Context
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import com.techfox.bananaprompt.R
import dev.liquiddroid.liquid.GlassAppearance
import io.github.neoruaa.glasmio.core.GlassColors
import io.github.neoruaa.glasmio.core.LocalGlassColors

const val PREF_FILE = "cubu_settings"
const val PREF_THEME = "pref_theme"
const val THEME_SYSTEM = 0
const val THEME_LIGHT = 1
const val THEME_DARK = 2

fun readGlassAppearance(context: Context): GlassAppearance {
    val prefs = context.getSharedPreferences(PREF_FILE, Context.MODE_PRIVATE)
    return when (prefs.getInt(PREF_THEME, THEME_SYSTEM)) {
        THEME_LIGHT -> GlassAppearance.Light
        THEME_DARK -> GlassAppearance.Dark
        else -> GlassAppearance.System
    }
}

fun saveGlassAppearance(context: Context, appearance: GlassAppearance) {
    val value = when (appearance) {
        GlassAppearance.Light -> THEME_LIGHT
        GlassAppearance.Dark -> THEME_DARK
        GlassAppearance.System -> THEME_SYSTEM
    }
    context.getSharedPreferences(PREF_FILE, Context.MODE_PRIVATE)
        .edit()
        .putInt(PREF_THEME, value)
        .apply()
}

@ExperimentalTextApi
val GoogleSansFlex = FontFamily(
    Font(
        resId = R.font.google_sans_flex,
        weight = FontWeight.Normal,
        style = FontStyle.Normal,
        variationSettings = FontVariation.Settings(
            FontVariation.weight(400),
            FontVariation.width(100f)
        )
    )
)

@OptIn(ExperimentalTextApi::class)
val AppTypography = Typography(
    displayLarge = Typography().displayLarge.copy(fontFamily = GoogleSansFlex),
    displayMedium = Typography().displayMedium.copy(fontFamily = GoogleSansFlex),
    displaySmall = Typography().displaySmall.copy(fontFamily = GoogleSansFlex),
    headlineLarge = Typography().headlineLarge.copy(fontFamily = GoogleSansFlex),
    headlineMedium = Typography().headlineMedium.copy(fontFamily = GoogleSansFlex),
    headlineSmall = Typography().headlineSmall.copy(fontFamily = GoogleSansFlex),
    titleLarge = Typography().titleLarge.copy(fontFamily = GoogleSansFlex),
    titleMedium = Typography().titleMedium.copy(fontFamily = GoogleSansFlex),
    titleSmall = Typography().titleSmall.copy(fontFamily = GoogleSansFlex),
    bodyLarge = Typography().bodyLarge.copy(fontFamily = GoogleSansFlex),
    bodyMedium = Typography().bodyMedium.copy(fontFamily = GoogleSansFlex),
    bodySmall = Typography().bodySmall.copy(fontFamily = GoogleSansFlex),
    labelLarge = Typography().labelLarge.copy(fontFamily = GoogleSansFlex),
    labelMedium = Typography().labelMedium.copy(fontFamily = GoogleSansFlex),
    labelSmall = Typography().labelSmall.copy(fontFamily = GoogleSansFlex)
)

/**
 * Derives MaterialTheme's ColorScheme directly from LiquidDroid's neutral iOS GlassColors
 * so pure black backgrounds, neutral elevated cards, crisp white labels, and the iOS accent
 * apply uniformly without wallpaper-tinted Material You surfaces bleeding through.
 */
fun glassToMaterialColorScheme(colors: GlassColors): ColorScheme {
    val accentContainer = colors.accent.copy(alpha = if (colors.isDark) 0.24f else 0.14f)
    val onAccentContainer = if (colors.isDark) Color.White else colors.accent
    val surfaceLow = if (colors.isDark) Color(0xFF141416) else Color(0xFFF2F2F7)
    val surfaceHigh = if (colors.isDark) Color(0xFF2C2C2E) else Color(0xFFE5E5EA)

    return if (colors.isDark) {
        darkColorScheme(
            primary = colors.accent,
            onPrimary = Color.White,
            primaryContainer = accentContainer,
            onPrimaryContainer = onAccentContainer,
            secondary = colors.accent,
            onSecondary = Color.White,
            secondaryContainer = surfaceHigh,
            onSecondaryContainer = colors.content,
            tertiary = colors.accent,
            onTertiary = Color.White,
            tertiaryContainer = surfaceHigh,
            onTertiaryContainer = colors.content,
            background = colors.groupedBackground,
            onBackground = colors.content,
            surface = colors.groupedBackground,
            onSurface = colors.content,
            surfaceVariant = colors.elevatedBackground,
            onSurfaceVariant = colors.secondaryContent,
            surfaceContainerLowest = colors.groupedBackground,
            surfaceContainerLow = surfaceLow,
            surfaceContainer = colors.elevatedBackground,
            surfaceContainerHigh = surfaceHigh,
            surfaceContainerHighest = surfaceHigh,
            outline = colors.subtleStroke,
            outlineVariant = colors.separator,
            error = colors.destructive,
            onError = Color.White,
            errorContainer = colors.destructive.copy(alpha = 0.22f),
            onErrorContainer = colors.destructive
        )
    } else {
        lightColorScheme(
            primary = colors.accent,
            onPrimary = Color.White,
            primaryContainer = accentContainer,
            onPrimaryContainer = onAccentContainer,
            secondary = colors.accent,
            onSecondary = Color.White,
            secondaryContainer = surfaceHigh,
            onSecondaryContainer = colors.content,
            tertiary = colors.accent,
            onTertiary = Color.White,
            tertiaryContainer = surfaceHigh,
            onTertiaryContainer = colors.content,
            background = colors.groupedBackground,
            onBackground = colors.content,
            surface = colors.groupedBackground,
            onSurface = colors.content,
            surfaceVariant = colors.elevatedBackground,
            onSurfaceVariant = colors.secondaryContent,
            surfaceContainerLowest = colors.elevatedBackground,
            surfaceContainerLow = surfaceLow,
            surfaceContainer = colors.elevatedBackground,
            surfaceContainerHigh = surfaceHigh,
            surfaceContainerHighest = surfaceHigh,
            outline = colors.subtleStroke,
            outlineVariant = colors.separator,
            error = colors.destructive,
            onError = Color.White,
            errorContainer = colors.destructive.copy(alpha = 0.14f),
            onErrorContainer = colors.destructive
        )
    }
}

@Composable
fun GlassMaterialThemeBridge(
    content: @Composable () -> Unit
) {
    val glassColors = LocalGlassColors.current
    val colorScheme = remember(glassColors) { glassToMaterialColorScheme(glassColors) }
    MaterialTheme(
        colorScheme = colorScheme,
        typography = AppTypography,
        content = content
    )
}

@Composable
fun isAppInDarkTheme(): Boolean = LocalGlassColors.current.isDark
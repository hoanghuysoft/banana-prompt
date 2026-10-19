package com.techfox.bananaprompt.ui.theme

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import com.techfox.bananaprompt.R

const val PREF_THEME = "pref_theme"
const val THEME_SYSTEM = 0
const val THEME_LIGHT = 1
const val THEME_DARK = 2

private val DarkColorScheme = darkColorScheme(
    primary = Purple80,
    secondary = PurpleGrey80,
    tertiary = Pink80,
    background = Color.Black,
)

private val LightColorScheme = lightColorScheme(
    primary = Purple40,
    secondary = PurpleGrey40,
    tertiary = Pink40
)

@ExperimentalTextApi
val GoogleSansFlex = FontFamily(
    Font(
        resId = R.font.google_sans_flex,
        weight = FontWeight.Normal,
        style = FontStyle.Normal,
        variationSettings = FontVariation.Settings(
            FontVariation.weight(400),
            FontVariation.width(100f),
//            FontVariation.Setting("ROND", 100f)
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

@OptIn(
    ExperimentalTextApi::class
)
@Composable
fun BananaPromptTheme(
    themeOverride: Int? = null,
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current

    val prefs = remember { context.getSharedPreferences("cubu_settings", Context.MODE_PRIVATE) }
    val themePref = themeOverride ?: prefs.getInt(PREF_THEME, THEME_SYSTEM)

    var trueBlackEnabled by remember {
        mutableStateOf(prefs.getBoolean("pref_true_black", true))
    }

    DisposableEffect(prefs) {
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { sharedPreferences, key ->
            if (key == "pref_true_black") {
                trueBlackEnabled = sharedPreferences.getBoolean("pref_true_black", true)
            }
        }
        prefs.registerOnSharedPreferenceChangeListener(listener)
        onDispose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }

    val darkTheme = when (themePref) {
        THEME_LIGHT -> false
        THEME_DARK -> true
        else -> isSystemInDarkTheme()
    }

    val colorScheme = when {
        dynamicColor -> {
            if (darkTheme) {
                val base = dynamicDarkColorScheme(context)
                if (trueBlackEnabled) {
                    base.copy(
                        background = Color.Black
                    )
                } else {
                    base
                }
            } else {
                dynamicLightColorScheme(context)
            }
        }
        darkTheme -> {
            if (trueBlackEnabled) {
                DarkColorScheme.copy(
                    background = Color.Black
                )
            } else {
                darkColorScheme(
                    primary = Purple80,
                    secondary = PurpleGrey80,
                    tertiary = Pink80
                )
            }
        }
        else -> LightColorScheme
    }

    MaterialExpressiveTheme(
        colorScheme = colorScheme,
        typography = AppTypography,
        content = content
    )
}

@Composable
fun isAppInDarkTheme(): Boolean {
    return MaterialTheme.colorScheme.surface.luminance() < 0.5f
}
package com.techfox.bananaprompt.ui.theme

import android.content.Context
import androidx.compose.runtime.Composable
import dev.liquiddroid.liquid.GlassAppearance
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

@Composable
fun isAppInDarkTheme(): Boolean = LocalGlassColors.current.isDark
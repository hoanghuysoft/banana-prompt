package com.techfox.bananaprompt.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.unit.dp

private val DarkColorScheme = darkColorScheme(
    primary = Purple80,
    secondary = PurpleGrey80,
    tertiary = Pink80
)

private val LightColorScheme = lightColorScheme(
    primary = Purple40,
    secondary = PurpleGrey40,
    tertiary = Pink40
)

@OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalTextApi::class)
@Composable
fun BananaPromptTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    MaterialExpressiveTheme(
        colorScheme = colorScheme,
        typography = Typography(
            displayLarge = MaterialTheme.typography.displayLarge.copy(fontFamily = GoogleSansFlex),
            displayMedium = MaterialTheme.typography.displayMedium.copy(fontFamily = GoogleSansFlex),
            displaySmall = MaterialTheme.typography.displaySmall.copy(fontFamily = GoogleSansFlex),
            headlineLarge = MaterialTheme.typography.headlineLarge.copy(fontFamily = GoogleSansFlex),
            headlineMedium = MaterialTheme.typography.headlineMedium.copy(fontFamily = GoogleSansFlex),
            headlineSmall = MaterialTheme.typography.headlineSmall.copy(fontFamily = GoogleSansFlex),
            titleLarge = MaterialTheme.typography.titleLarge.copy(fontFamily = GoogleSansFlex),
            titleMedium = MaterialTheme.typography.titleMedium.copy(fontFamily = GoogleSansFlex),
            titleSmall = MaterialTheme.typography.titleSmall.copy(fontFamily = GoogleSansFlex),
            bodyLarge = MaterialTheme.typography.bodyLarge.copy(fontFamily = GoogleSansFlex),
            bodyMedium = MaterialTheme.typography.bodyMedium.copy(fontFamily = GoogleSansFlex),
            bodySmall = MaterialTheme.typography.bodySmall.copy(fontFamily = GoogleSansFlex),
            labelLarge = MaterialTheme.typography.labelLarge.copy(fontFamily = GoogleSansFlex),
            labelMedium = MaterialTheme.typography.labelMedium.copy(fontFamily = GoogleSansFlex),
            labelSmall = MaterialTheme.typography.labelSmall.copy(fontFamily = GoogleSansFlex)
        ),
        shapes = Shapes,
        content = content
    )
}
private val Shapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(24.dp)
)
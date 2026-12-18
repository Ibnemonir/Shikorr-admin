package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

enum class AppThemeMode {
    SYSTEM,
    LIGHT,
    DARK,
}

private val DarkColorScheme = darkColorScheme(
    primary = ShikorrForestBright,
    onPrimary = ShikorrForestDark,
    primaryContainer = ShikorrForestContainerDark,
    onPrimaryContainer = ShikorrForestContainerLight,
    secondary = ShikorrOrange,
    onSecondary = ShikorrForestDark,
    secondaryContainer = ShikorrOrangeContainerDark,
    onSecondaryContainer = ShikorrOrangeContainerLight,
    background = ShikorrDarkBg,
    onBackground = ShikorrDarkText,
    surface = ShikorrDarkSurface,
    onSurface = ShikorrDarkText,
    surfaceVariant = ShikorrDarkContainer,
    onSurfaceVariant = ShikorrMutedTextDark,
    outline = ShikorrOutlineDark,
    error = ShikorrErrorDark,
)

private val LightColorScheme = lightColorScheme(
    primary = ShikorrForest,
    onPrimary = Color.White,
    primaryContainer = ShikorrForestContainerLight,
    onPrimaryContainer = ShikorrForestDark,
    secondary = ShikorrOrange,
    onSecondary = ShikorrForestDark,
    secondaryContainer = ShikorrOrangeContainerLight,
    onSecondaryContainer = ShikorrOrangeDark,
    background = ShikorrCream,
    onBackground = ShikorrLightText,
    surface = ShikorrSurfaceLight,
    onSurface = ShikorrLightText,
    surfaceVariant = ShikorrSurfaceVariantLight,
    onSurfaceVariant = ShikorrMutedTextLight,
    outline = ShikorrOutlineLight,
    error = ShikorrErrorLight,
)

@Composable
fun ShikorrTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content,
    )
}

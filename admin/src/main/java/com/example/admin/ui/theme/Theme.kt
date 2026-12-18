package com.example.admin.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val DarkColorScheme = darkColorScheme(
    primary = AdminEmerald,
    onPrimary = Color.White,
    secondary = AdminAmber,
    onSecondary = AdminSlateDark,
    primaryContainer = AdminContainerDark,
    onPrimaryContainer = Color.White,
    secondaryContainer = AdminContainerDark,
    onSecondaryContainer = AdminAmber,
    background = AdminSurfaceDark,
    onBackground = Color(0xFFF8FAFC),
    surface = AdminSurfaceDark,
    onSurface = Color(0xFFF8FAFC),
    surfaceVariant = AdminContainerDark,
    onSurfaceVariant = AdminMutedTextDark,
    outline = AdminOutlineDark,
    error = AdminErrorDark,
)

private val LightColorScheme = lightColorScheme(
    primary = AdminForest,
    onPrimary = Color.White,
    secondary = AdminAmber,
    onSecondary = Color.White,
    primaryContainer = AdminEmeraldSoft,
    onPrimaryContainer = AdminForest,
    secondaryContainer = AdminAmberSoft,
    onSecondaryContainer = AdminSlateDark,
    background = AdminCreamBackground,
    onBackground = AdminSlateDark,
    surface = AdminSurfaceLight,
    onSurface = AdminSlateDark,
    surfaceVariant = Color(0xFFEEF2EE),
    onSurfaceVariant = AdminMutedTextLight,
    outline = AdminOutlineLight,
    error = AdminErrorLight,
)

@Composable
fun ShikorrAdminTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = AdminTypography,
        content = content,
    )
}

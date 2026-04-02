package com.example.pilipili.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val LightColors = lightColorScheme(
    primary = MainRed,
    onPrimary = White,
    secondary = SubGreen,
    onSecondary = White,
    tertiary = SubBlack,
    onTertiary = White,
    background = AppBackground,
    onBackground = SubBlack,
    surface = AppBackground,
    onSurface = SubBlack,
    error = MainRed,
    onError = White
)

private val DarkColors = darkColorScheme(
    primary = MainRed,
    onPrimary = White,
    secondary = SubGreen,
    onSecondary = White,
    tertiary = White,
    onTertiary = SubBlack,
    background = SubBlack,
    onBackground = White,
    surface = SubBlack,
    onSurface = White,
    error = MainRed,
    onError = White
)

@Composable
fun PiliPiliTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = Typography,
        content = content
    )
}
package com.movietracker.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val CinemaScheme = darkColorScheme(
    primary = CinemaAccent,
    onPrimary = CinemaText,
    secondary = CinemaGold,
    onSecondary = CinemaBackground,
    tertiary = CinemaGold,
    onTertiary = CinemaBackground,
    background = CinemaBackground,
    onBackground = CinemaText,
    surface = CinemaSurface,
    onSurface = CinemaText,
    surfaceVariant = CinemaSurfaceVariant,
    onSurfaceVariant = CinemaTextMuted,
    surfaceContainer = CinemaCard,
    outline = CinemaOutline,
    outlineVariant = CinemaOutline,
    error = CinemaDanger,
    onError = CinemaText,
    scrim = CinemaBackground,
)

@Composable
fun MovieTrackerTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = CinemaScheme,
        typography = MovieTrackerTypography,
        content = content,
    )
}

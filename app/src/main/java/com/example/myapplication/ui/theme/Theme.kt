package com.example.myapplication.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val DarkColorScheme = darkColorScheme(
    primary = SignalOrange,
    onPrimary = Color.White,
    primaryContainer = Color(0xFF73331F),
    onPrimaryContainer = Color(0xFFFFDACC),
    secondary = Color(0xFF8BD3B1),
    onSecondary = Ink,
    secondaryContainer = Color(0xFF25483B),
    onSecondaryContainer = Color(0xFFD9F6E7),
    tertiary = Color(0xFFEBCB83),
    background = Night,
    onBackground = NightText,
    surface = NightRaised,
    onSurface = NightText,
    surfaceVariant = Color(0xFF29342F),
    onSurfaceVariant = NightMuted,
    outline = Color(0xFF84928C),
)

private val LightColorScheme = lightColorScheme(
    primary = SignalOrange,
    onPrimary = Color.White,
    primaryContainer = SignalOrangeSoft,
    onPrimaryContainer = Ink,
    secondary = DoneGreen,
    onSecondary = Color.White,
    secondaryContainer = DoneGreenSoft,
    onSecondaryContainer = Ink,
    tertiary = Color(0xFF8A5A18),
    background = Paper,
    onBackground = Ink,
    surface = PaperRaised,
    onSurface = Ink,
    surfaceVariant = Color(0xFFEAE3D8),
    onSurfaceVariant = InkMuted,
    outline = Color(0xFF7B8983),
)

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}

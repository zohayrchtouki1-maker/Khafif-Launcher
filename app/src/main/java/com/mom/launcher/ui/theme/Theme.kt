package com.mom.launcher.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection

private val KhafifDarkColorScheme = darkColorScheme(
    primary = Color(0xFF4F9CF9),
    onPrimary = Color(0xFF06162A),
    primaryContainer = Color(0xFF1A2D4A),
    onPrimaryContainer = Color(0xFFD6E7FF),
    secondary = Color(0xFF38BDF8),
    onSecondary = Color(0xFF062030),
    background = Color(0xFF0B0E14),
    onBackground = Color(0xFFF1F5F9),
    surface = Color(0xFF161B24),
    onSurface = Color(0xFFF1F5F9),
    surfaceVariant = Color(0xFF1F2633),
    onSurfaceVariant = Color(0xFFA8B3C7),
    error = Color(0xFFEF4444),
    onError = Color(0xFFFFFFFF),
    outline = Color(0xFF2E3748)
)

@Composable
fun KhafifLauncherTheme(content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        MaterialTheme(
            colorScheme = KhafifDarkColorScheme,
            content = content
        )
    }
}

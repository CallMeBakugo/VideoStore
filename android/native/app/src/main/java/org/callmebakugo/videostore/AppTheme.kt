package org.callmebakugo.videostore

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.ui.graphics.Color

internal enum class AppTheme(val key: String, val label: String, val colors: ColorScheme) {
    Hackerman("hackerman", "Hackerman", omarchyColors(
        background = Color(0xFF0B0C16),
        darkerBackground = Color(0xFF06060C),
        lighterBackground = Color(0xFF151828),
        foreground = Color(0xFFDDF7FF),
        darkForeground = Color(0xFF6A6E95),
        lightForeground = Color(0xFFB5C5DB),
        accent = Color(0xFF82FB9C),
        selection = Color(0xFF1F253A),
        muted = Color(0xFF2D3450),
        cyan = Color(0xFF7CF8F7),
        magenta = Color(0xFF86A7DF),
        red = Color(0xFF50F872), // Hackerman's red is intentionally green.
    )),
    // Preserve VideoStore's original Material 3 dark scheme without any overrides.
    Green("green", "Green", darkColorScheme()),
    Catppuccin("catppuccin", "Catppuccin", omarchyColors(
        background = Color(0xFF1E1E2E),
        darkerBackground = Color(0xFF101019),
        lighterBackground = Color(0xFF313244),
        foreground = Color(0xFFCDD6F4),
        darkForeground = Color(0xFF6C7086),
        lightForeground = Color(0xFFBAC2DE),
        accent = Color(0xFF89B4FA),
        selection = Color(0xFF45475A),
        muted = Color(0xFF585B70),
        cyan = Color(0xFF94E2D5),
        magenta = Color(0xFFF5C2E7),
        red = Color(0xFFF38BA8),
    ));

    companion object {
        fun fromKey(key: String?): AppTheme = entries.firstOrNull { it.key == key } ?: Hackerman
    }
}

private fun omarchyColors(
    background: Color, darkerBackground: Color, lighterBackground: Color,
    foreground: Color, darkForeground: Color, lightForeground: Color,
    accent: Color, selection: Color, muted: Color, cyan: Color, magenta: Color, red: Color,
) = darkColorScheme(
    primary = accent,
    onPrimary = darkerBackground,
    primaryContainer = selection,
    onPrimaryContainer = accent,
    inversePrimary = selection,
    secondary = cyan,
    onSecondary = darkerBackground,
    secondaryContainer = muted,
    onSecondaryContainer = foreground,
    tertiary = magenta,
    onTertiary = darkerBackground,
    tertiaryContainer = selection,
    onTertiaryContainer = magenta,
    background = background,
    onBackground = foreground,
    surface = background,
    onSurface = foreground,
    surfaceVariant = selection,
    onSurfaceVariant = lightForeground,
    surfaceTint = accent,
    inverseSurface = foreground,
    inverseOnSurface = background,
    error = red,
    onError = darkerBackground,
    errorContainer = selection,
    onErrorContainer = red,
    outline = darkForeground,
    outlineVariant = muted,
    scrim = darkerBackground,
    surfaceBright = selection,
    surfaceDim = darkerBackground,
    surfaceContainerLowest = darkerBackground,
    surfaceContainerLow = background,
    surfaceContainer = lighterBackground,
    surfaceContainerHigh = lighterBackground,
    surfaceContainerHighest = selection,
)

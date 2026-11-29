package zone.thewired.droid.core.designsystem.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf

private val LocalWiredColors = staticCompositionLocalOf { Palettes.forTheme(ThemeName.Wired) }

/**
 * Applies [themeName] to [content]: Material 3 components get a colour scheme
 * built from the palette, and [WiredTheme.colors] exposes the full palette.
 * Every theme is dark; there is no light theme and no dynamic colour.
 */
@Composable
public fun WiredTheme(
    themeName: ThemeName = ThemeName.Wired,
    content: @Composable () -> Unit,
) {
    val colors = Palettes.forTheme(themeName)
    CompositionLocalProvider(LocalWiredColors provides colors) {
        MaterialTheme(
            colorScheme = colors.toColorScheme(),
            typography = wiredTypography(),
            content = content,
        )
    }
}

/** Reads the current theme inside [WiredTheme]. */
public object WiredTheme {
    /** The current palette. */
    public val colors: WiredColors
        @Composable
        @ReadOnlyComposable
        get() = LocalWiredColors.current
}

private fun WiredColors.toColorScheme(): ColorScheme =
    darkColorScheme(
        primary = accent,
        onPrimary = background,
        secondary = accent,
        onSecondary = background,
        tertiary = ok,
        onTertiary = background,
        background = background,
        onBackground = foreground,
        surface = background,
        onSurface = foreground,
        surfaceVariant = barBackground,
        onSurfaceVariant = barForeground,
        surfaceContainer = barBackground,
        outline = borderIdle,
        outlineVariant = borderIdle,
        error = error,
        onError = background,
        scrim = scrim,
    )

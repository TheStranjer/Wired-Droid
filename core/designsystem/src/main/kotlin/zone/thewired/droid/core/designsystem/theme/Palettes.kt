package zone.thewired.droid.core.designsystem.theme

import androidx.compose.ui.graphics.Color

/**
 * The three palettes, copied from WiredFE's `src/theme/tokens.css`. This file
 * and [WiredColors] are the only places a colour literal may appear
 * (decision 9; the architecture tests enforce it).
 */
internal object Palettes {
    /** `:root` in tokens.css. */
    private val wired =
        WiredColors(
            background = Color(0xFF0A0A0A),
            foreground = Color(0xFFD0D0D0),
            dim = Color(0xFF8F8F8F),
            accent = Color(0xFF8DFFAA),
            borderFocus = Color(0xFF66FF33),
            borderIdle = Color(0xFF1F7A3A),
            iconIdle = Color(0xFF4C855A),
            barBackground = Color(0xFF161616),
            barForeground = Color(0xFFB8B8B8),
            ok = Color(0xFF33DD66),
            warn = Color(0xFFE0B040),
            error = Color(0xFFFF5050),
            scrim = Color(0xB30A0A0A),
            visibilityPublic = Color(0xFF66FF33),
            visibilityUnlisted = Color(0xFF4C855A),
            visibilityFollowers = Color(0xFFF2D34B),
            visibilityLocal = Color(0xFF4DA6FF),
            visibilityDirect = Color(0xFFFF5050),
        )

    /** `[data-theme='lain']` in tokens.css. */
    private val lain =
        WiredColors(
            background = Color(0xFF0B0A0C),
            foreground = Color(0xFFD7C6CC),
            dim = Color(0xFFA3868F),
            accent = Color(0xFFE0507A),
            borderFocus = Color(0xFFE0507A),
            borderIdle = Color(0xFFA84763),
            iconIdle = Color(0xFFB54264),
            barBackground = Color(0xFF2A1119),
            barForeground = Color(0xFFF0A0B8),
            ok = Color(0xFF6FDC8C),
            warn = Color(0xFFE8B04A),
            error = Color(0xFFFF6B6B),
            scrim = Color(0xB30B0A0C),
            visibilityPublic = Color(0xFF66FF33),
            visibilityUnlisted = Color(0xFF4C855A),
            visibilityFollowers = Color(0xFFF2D34B),
            visibilityLocal = Color(0xFF4DA6FF),
            visibilityDirect = Color(0xFFFF5050),
        )

    /** `[data-theme='bnet']` in tokens.css. */
    private val bnet =
        WiredColors(
            background = Color(0xFF000000),
            foreground = Color(0xFFE8E8E8),
            dim = Color(0xFF9A9A9A),
            accent = Color(0xFFF2D34B),
            borderFocus = Color(0xFFF2D34B),
            borderIdle = Color(0xFF8C7424),
            iconIdle = Color(0xFF9D8931),
            barBackground = Color(0xFF1B2A44),
            barForeground = Color(0xFFCFD8E8),
            ok = Color(0xFF52D452),
            warn = Color(0xFFFF9D3B),
            error = Color(0xFFFF6B6B),
            scrim = Color(0xB3000000),
            visibilityPublic = Color(0xFF66FF33),
            visibilityUnlisted = Color(0xFF4C855A),
            visibilityFollowers = Color(0xFFF2D34B),
            visibilityLocal = Color(0xFF4DA6FF),
            visibilityDirect = Color(0xFFFF5050),
        )

    /** The palette of [theme]. */
    fun forTheme(theme: ThemeName): WiredColors =
        when (theme) {
            ThemeName.Wired -> wired
            ThemeName.Lain -> lain
            ThemeName.Bnet -> bnet
        }
}

package zone.thewired.droid.core.designsystem.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

/**
 * One theme's colours, named after WiredFE's tokens (`src/theme/tokens.css`).
 *
 * Every text colour clears 4.5:1 against both [background] and [barBackground]
 * (WCAG AA); `WiredColorsContrastTest` keeps it that way.
 */
@Immutable
public data class WiredColors(
    /** The page background. */
    val background: Color,
    /** Ordinary text. */
    val foreground: Color,
    /** Secondary text: timestamps, counts, hints. The floor of the contrast ladder. */
    val dim: Color,
    /** The accent: links, the active item, the prompt. */
    val accent: Color,
    /** The border of whatever holds focus. */
    val borderFocus: Color,
    /** Every other border and divider. */
    val borderIdle: Color,
    /**
     * Icons at rest: the accent, muted. Clears 3:1 against [background] and [barBackground]
     * (WCAG non-text contrast).
     */
    val iconIdle: Color,
    /** Bars: the top bar, the bottom bar, dialogs. */
    val barBackground: Color,
    /** Text on bars. */
    val barForeground: Color,
    /** Success. */
    val ok: Color,
    /** Warnings. */
    val warn: Color,
    /** Errors. */
    val error: Color,
    /** The tint behind a modal. Not text. */
    val scrim: Color,
    /** Public posts, bright green: anyone, listed. Fixed across themes. */
    val visibilityPublic: Color,
    /** Unlisted posts, muted green: anyone with the link. Fixed across themes. */
    val visibilityUnlisted: Color,
    /** Followers-only posts, bright yellow. Fixed across themes. */
    val visibilityFollowers: Color,
    /** Local-only posts, bright blue: this server only. Fixed across themes. */
    val visibilityLocal: Color,
    /** Direct posts, bright red: mentioned people only. Fixed across themes. */
    val visibilityDirect: Color,
)

package zone.thewired.droid.core.designsystem.component

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import zone.thewired.droid.core.designsystem.icon.Glyph
import zone.thewired.droid.core.designsystem.theme.WiredTheme

/** Horizontal breathing room around the icon, as in [GlyphButton]. */
private val STATUS_PADDING = 4.dp

/** The row height, matching [GlyphButton]'s touch target so the two line up. */
private val STATUS_HEIGHT = 48.dp

/**
 * A glyph that states something and is not a button: [glyph] tinted [tint] if specified, else
 * [WiredColors.borderFocus] when [isLit], else [WiredColors.iconIdle]. A [count] above zero is badged on
 * its corner. Screen readers hear one node saying [label]; it has no role and no click action.
 */
@Composable
public fun StatusGlyph(
    glyph: Glyph,
    label: String,
    modifier: Modifier = Modifier,
    count: Int? = null,
    isLit: Boolean = false,
    tint: Color = Color.Unspecified,
) {
    val colour =
        when {
            tint.isSpecified -> tint
            isLit -> WiredTheme.colors.borderFocus
            else -> WiredTheme.colors.iconIdle
        }
    Box(
        modifier =
            modifier
                .clearAndSetSemantics { contentDescription = label }
                .padding(horizontal = STATUS_PADDING)
                .height(STATUS_HEIGHT),
        contentAlignment = Alignment.Center,
    ) {
        BadgedGlyphIcon(glyph = glyph, tint = colour, badgeCount = count?.takeIf { it > 0 })
    }
}

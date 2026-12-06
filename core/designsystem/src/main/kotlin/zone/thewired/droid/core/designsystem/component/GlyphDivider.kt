package zone.thewired.droid.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import zone.thewired.droid.core.designsystem.theme.WiredTheme

/** Horizontal breathing room either side of the bar. */
private val DIVIDER_PADDING = 4.dp

/** The divider's height, matching [GlyphButton]'s touch target so the two line up. */
private val DIVIDER_HEIGHT = 48.dp

/** The bar's width. */
private val DIVIDER_WIDTH = 1.dp

/** A thin upright bar that separates read-only glyphs from the buttons beside them in a row. */
@Composable
public fun GlyphDivider(modifier: Modifier = Modifier) {
    Box(
        modifier =
            modifier
                .clearAndSetSemantics {}
                .padding(horizontal = DIVIDER_PADDING)
                .height(DIVIDER_HEIGHT),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier =
                Modifier
                    .width(DIVIDER_WIDTH)
                    .height(LocalGlyphSize.current)
                    .background(WiredTheme.colors.borderIdle),
        )
    }
}

package zone.thewired.droid.core.designsystem.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.movableContentOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/** The narrowest slot a tool may shrink to before the row wraps instead. */
private val MIN_SLOT = 36.dp

/** The widest slot, the usual touch target. */
private val MAX_SLOT = 48.dp

/** The smallest glyph the row draws. */
private val MIN_GLYPH = 16.dp

/** The largest glyph the row draws. */
private val MAX_GLYPH = 24.dp

/** The gap between wrapped tools. */
private val WRAP_GAP = 4.dp

/**
 * A row of [toolCount] tool glyphs (the [GlyphButton]s in [content]) that shrinks to fit one line. The
 * caller passes how many tools it will draw. The tools share the width equally, so their slots tile the
 * row; a slot is at most 48dp, and the glyph is half the slot, from 16dp to 24dp. Where even 36dp slots
 * do not fit, the row wraps with full-size tools.
 */
@Composable
public fun GlyphToolRow(
    toolCount: Int,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val latestContent by rememberUpdatedState(content)
    val tools = remember { movableContentOf { latestContent() } }
    BoxWithConstraints(modifier.fillMaxWidth()) {
        val slot = maxWidth / toolCount.coerceAtLeast(1)
        if (slot >= MIN_SLOT) {
            CompositionLocalProvider(
                LocalMinimumInteractiveComponentSize provides slot.coerceAtMost(MAX_SLOT),
                LocalGlyphSize provides (slot / 2).coerceIn(minimumValue = MIN_GLYPH, maximumValue = MAX_GLYPH),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    tools()
                }
            }
        } else {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(WRAP_GAP)) { tools() }
        }
    }
}

package zone.thewired.droid.core.designsystem.component

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.Placeable
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** One size the row can take; the row starts at the first and steps down while its children overflow. */
private enum class GlyphRowTier(
    /** The side of each glyph. */
    val glyph: Dp,
    /** The smallest touch target of each button. */
    val touch: Dp,
    /** Whether counts are badged on the glyph instead of written beside it. */
    val areCountsBadged: Boolean,
) {
    /** Full-size glyphs, counts beside them. */
    Roomy(glyph = 24.dp, touch = 48.dp, areCountsBadged = false),

    /** Smaller glyphs, counts still beside them. */
    Snug(glyph = 20.dp, touch = 40.dp, areCountsBadged = false),

    /** The same smaller glyphs, counts badged on them to save width. */
    Badged(glyph = 20.dp, touch = 40.dp, areCountsBadged = true),

    /** The smallest glyphs, counts badged. */
    Tight(glyph = 16.dp, touch = 32.dp, areCountsBadged = true),
}

/** The next smaller tier, or null at the smallest. */
private fun GlyphRowTier.next(): GlyphRowTier? = GlyphRowTier.entries.getOrNull(ordinal + 1)

/**
 * A row of glyphs ([GlyphButton]s, [StatusGlyph]s, small groups of them) that always fits one line. It
 * starts at full size with counts written beside the glyphs, and while the children are wider than the
 * row it steps down: smaller glyphs and touch targets, then counts badged on the glyph
 * ([content] gets `areCountsBadged = true`; pass it to [GlyphButton]'s `isCountBadged`), then the
 * smallest size. Children share the spare width as equal gaps, with the first at the start and the last
 * at the end. If they still overflow at the smallest size they are packed from the start with no gap;
 * the row never wraps. A change of width starts again from full size.
 */
@Composable
public fun GlyphFitRow(
    modifier: Modifier = Modifier,
    content: @Composable (areCountsBadged: Boolean) -> Unit,
) {
    BoxWithConstraints(modifier.fillMaxWidth()) {
        var tier by remember(maxWidth) { mutableStateOf(GlyphRowTier.Roomy) }
        // The tier this composition drew its children at; the measure block steps down from this one, so
        // a second measure before the recomposition lands cannot step down twice.
        val drawnTier = tier
        CompositionLocalProvider(
            LocalGlyphSize provides drawnTier.glyph,
            LocalMinimumInteractiveComponentSize provides drawnTier.touch,
        ) {
            Layout(
                content = { content(drawnTier.areCountsBadged) },
                modifier = Modifier.fillMaxWidth(),
            ) { measurables, constraints ->
                val placeables = measurables.map { it.measure(Constraints(maxHeight = constraints.maxHeight)) }
                val total = placeables.sumOf { it.width }
                val next = drawnTier.next()
                // Deliberate: writing state while measuring recomposes at the smaller tier, and the row
                // is measured again one frame later. This pass is laid out at the old size.
                if (total > constraints.maxWidth && next != null) tier = next
                val height = placeables.maxOfOrNull { it.height } ?: 0
                layout(width = constraints.maxWidth, height = height) {
                    placeRow(placeables = placeables, total = total, width = constraints.maxWidth, height = height)
                }
            }
        }
    }
}

/**
 * Places [placeables] left to right, each centred in [height]. When their [total] width fits [width] the
 * spare room is split into equal gaps between them (a single one sits at the start); otherwise they are
 * packed with no gap.
 */
private fun Placeable.PlacementScope.placeRow(
    placeables: List<Placeable>,
    total: Int,
    width: Int,
    height: Int,
) {
    val gap = if (placeables.size > 1 && total <= width) (width - total) / (placeables.size - 1) else 0
    var x = 0
    placeables.forEach { placeable ->
        placeable.place(x = x, y = (height - placeable.height) / 2)
        x += placeable.width + gap
    }
}

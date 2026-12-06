package zone.thewired.droid.core.designsystem.component

import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** The icon's side at full size; the drawables are drawn on a 24dp grid. The default of [LocalGlyphSize]. */
private val DEFAULT_GLYPH_SIZE = 24.dp

/**
 * The side of the icon that [GlyphButton] and [StatusGlyph] draw. A [GlyphToolRow] that is short of room
 * provides a smaller one for its tools.
 */
public val LocalGlyphSize: ProvidableCompositionLocal<Dp> = staticCompositionLocalOf { DEFAULT_GLYPH_SIZE }

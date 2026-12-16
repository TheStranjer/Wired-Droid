package zone.thewired.droid.core.ui.emoji

import android.graphics.Paint

/** One paint, kept to ask the phone's fonts which emoji they can draw. */
private val GLYPH_PAINT = Paint()

/** Whether the phone's fonts draw [emoji] as one glyph; the picker leaves out what would show as an empty box. */
internal fun hasGlyph(emoji: String): Boolean = GLYPH_PAINT.hasGlyph(emoji)

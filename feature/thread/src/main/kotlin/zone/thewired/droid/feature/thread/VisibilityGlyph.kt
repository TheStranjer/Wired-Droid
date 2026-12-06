package zone.thewired.droid.feature.thread

import zone.thewired.droid.core.designsystem.icon.Glyph
import zone.thewired.droid.core.model.Visibility

/** The glyph that stands for this visibility under a focused post. */
internal fun Visibility.glyph(): Glyph =
    when (this) {
        Visibility.Public -> Glyph.VisibilityPublic
        Visibility.Unlisted -> Glyph.VisibilityUnlisted
        Visibility.FollowersOnly -> Glyph.VisibilityPrivate
        Visibility.Direct -> Glyph.VisibilityDirect
        Visibility.LocalOnly -> Glyph.Home
    }

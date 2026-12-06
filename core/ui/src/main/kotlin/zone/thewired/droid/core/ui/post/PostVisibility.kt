package zone.thewired.droid.core.ui.post

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color
import zone.thewired.droid.core.designsystem.icon.Glyph
import zone.thewired.droid.core.designsystem.theme.WiredColors
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.model.Visibility
import zone.thewired.droid.core.ui.R

/** The glyph that stands for this audience: a globe, an open lock, a closed lock, an envelope or a home. */
internal fun Visibility.glyph(): Glyph =
    when (this) {
        Visibility.Public -> Glyph.VisibilityPublic
        Visibility.Unlisted -> Glyph.VisibilityUnlisted
        Visibility.FollowersOnly -> Glyph.VisibilityPrivate
        Visibility.Direct -> Glyph.VisibilityDirect
        Visibility.LocalOnly -> Glyph.Home
    }

/** The theme-independent colour that marks this audience. */
@Composable
@ReadOnlyComposable
internal fun Visibility.tint(): Color = tintIn(WiredTheme.colors)

/** The colour among [colors] that marks this audience. */
private fun Visibility.tintIn(colors: WiredColors): Color =
    when (this) {
        Visibility.Public -> colors.visibilityPublic
        Visibility.Unlisted -> colors.visibilityUnlisted
        Visibility.FollowersOnly -> colors.visibilityFollowers
        Visibility.LocalOnly -> colors.visibilityLocal
        Visibility.Direct -> colors.visibilityDirect
    }

/** The spoken and written name of this audience. */
@StringRes
internal fun Visibility.labelRes(): Int =
    when (this) {
        Visibility.Public -> R.string.post_visibility_public
        Visibility.Unlisted -> R.string.post_visibility_unlisted
        Visibility.FollowersOnly -> R.string.post_visibility_followers
        Visibility.Direct -> R.string.post_visibility_direct
        Visibility.LocalOnly -> R.string.post_visibility_local
    }

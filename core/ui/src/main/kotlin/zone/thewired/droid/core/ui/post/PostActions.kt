package zone.thewired.droid.core.ui.post

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import zone.thewired.droid.core.designsystem.component.GlyphButton
import zone.thewired.droid.core.designsystem.icon.Glyph
import zone.thewired.droid.core.model.Post
import zone.thewired.droid.core.model.Visibility
import zone.thewired.droid.core.ui.R

/**
 * The row of icon buttons under a post: reply, boost, favourite and bookmark.
 * Boosting is off for posts that are not meant to be passed on.
 */
@Composable
internal fun PostActions(
    post: Post,
    onAction: (PostAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        GlyphButton(
            glyph = Glyph.Reply,
            label = stringResource(R.string.post_reply),
            onClick = { onAction(PostAction.Reply) },
            count = post.repliesCount,
        )
        GlyphButton(
            glyph = Glyph.Boost,
            label = stringResource(R.string.post_boost),
            onClick = { onAction(PostAction.ToggleBoost) },
            count = post.boostsCount,
            isActive = post.isBoosted,
            enabled = post.isBoostable(),
        )
        GlyphButton(
            glyph = Glyph.Favourite,
            label = stringResource(R.string.post_favourite),
            onClick = { onAction(PostAction.ToggleFavourite) },
            count = post.favouritesCount,
            isActive = post.isFavourited,
        )
        GlyphButton(
            glyph = Glyph.Bookmark,
            label = stringResource(R.string.post_bookmark),
            onClick = { onAction(PostAction.ToggleBookmark) },
            isActive = post.isBookmarked,
        )
    }
}

/** Whether the post may be boosted: not when only followers or the mentioned accounts may see it. */
internal fun Post.isBoostable(): Boolean = visibility != Visibility.Direct && visibility != Visibility.FollowersOnly

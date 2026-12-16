package zone.thewired.droid.core.ui.post

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import zone.thewired.droid.core.designsystem.component.GlyphButton
import zone.thewired.droid.core.designsystem.component.GlyphDivider
import zone.thewired.droid.core.designsystem.component.GlyphFitRow
import zone.thewired.droid.core.designsystem.component.StatusGlyph
import zone.thewired.droid.core.designsystem.icon.Glyph
import zone.thewired.droid.core.model.EngagementKind
import zone.thewired.droid.core.model.Post
import zone.thewired.droid.core.model.Visibility
import zone.thewired.droid.core.protocol.Capability
import zone.thewired.droid.core.protocol.has
import zone.thewired.droid.core.ui.R
import zone.thewired.droid.core.ui.account.LocalAccountCapabilities
import zone.thewired.droid.core.ui.emoji.EmojiPickerSheet

/**
 * The row under a post. First comes a read-only glyph, tinted to match, that says who can see the post,
 * then a bar, then the icon buttons: reply, boost, quote, favourite, react, bookmark and more. A glyph is
 * bright when its count is above zero; the reader's own boost, favourite and bookmark are underlined and
 * selected. Boosting is off for posts that are not meant to be passed on; quote shows only for such posts
 * on servers that take quotes, and react only on servers that take reactions. A long press on boost, quote
 * or favourite asks who did it. More opens [PostOverflowMenu]. The row stays on one line: where the card
 * is too narrow for every button at full size, it shrinks its glyphs and then badges its counts.
 */
@Composable
internal fun PostActions(
    post: Post,
    onAction: (PostAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val capabilities = LocalAccountCapabilities.current
    GlyphFitRow(modifier = modifier.fillMaxWidth()) { areCountsBadged ->
        VisibilityMark(visibility = post.visibility)
        GlyphButton(
            glyph = Glyph.Reply,
            label = countedLabel(stringResource(R.string.post_reply), post.repliesCount, areCountsBadged),
            onClick = { onAction(PostAction.Reply) },
            count = post.repliesCount,
            isCountBadged = areCountsBadged,
        )
        GlyphButton(
            glyph = Glyph.Boost,
            label = countedLabel(stringResource(R.string.post_boost), post.boostsCount, areCountsBadged),
            onClick = { onAction(PostAction.ToggleBoost) },
            count = post.boostsCount,
            isCountBadged = areCountsBadged,
            isLit = post.boostsCount > 0,
            isActive = post.isBoosted,
            isMarked = post.isBoosted,
            enabled = post.isBoostable(),
            onLongClick = { onAction(PostAction.OpenEngagement(kind = EngagementKind.Boosts)) },
            longClickLabel = stringResource(R.string.post_who_boosted),
        )
        if (capabilities.has(Capability.QuotePosting) && post.isBoostable()) {
            QuoteButton(post = post, onAction = onAction, areCountsBadged = areCountsBadged)
        }
        GlyphButton(
            glyph = Glyph.Favourite,
            label = countedLabel(stringResource(R.string.post_favourite), post.favouritesCount, areCountsBadged),
            onClick = { onAction(PostAction.ToggleFavourite) },
            count = post.favouritesCount,
            isCountBadged = areCountsBadged,
            isLit = post.favouritesCount > 0,
            isActive = post.isFavourited,
            isMarked = post.isFavourited,
            onLongClick = { onAction(PostAction.OpenEngagement(kind = EngagementKind.Favourites)) },
            longClickLabel = stringResource(R.string.post_favourited_by),
        )
        if (capabilities.has(Capability.EmojiReactions)) {
            ReactButton(
                isCustomAllowed = capabilities.has(Capability.CustomEmojiReactions),
                onAction = onAction,
            )
        }
        GlyphButton(
            glyph = Glyph.Bookmark,
            label = stringResource(R.string.post_bookmark),
            onClick = { onAction(PostAction.ToggleBookmark) },
            isActive = post.isBookmarked,
            isMarked = post.isBookmarked,
        )
        PostOverflowMenu(post = post, onAction = onAction)
    }
}

/**
 * The glyph that says who can see the post and the bar after it, as one child of the row so the row's
 * spacing never separates them. It is as tall as a button, so the status glyph (a fixed 48dp) shrinks with
 * the row and shares its line.
 */
@Composable
private fun VisibilityMark(visibility: Visibility) {
    Row(
        modifier = Modifier.height(LocalMinimumInteractiveComponentSize.current),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        StatusGlyph(
            glyph = visibility.glyph(),
            label = stringResource(visibility.labelRes()),
            tint = visibility.tint(),
        )
        GlyphDivider()
    }
}

/**
 * [label] with [count] after it when counts are badged and there are some, so the spoken name matches the
 * unbadged button's.
 */
private fun countedLabel(
    label: String,
    count: Int?,
    areCountsBadged: Boolean,
): String = if (areCountsBadged && count != null && count > 0) "$label $count" else label

/**
 * The quote button: bright when the server counts quotes and there are some, with that count beside it, or
 * badged on it when [areCountsBadged].
 */
@Composable
private fun QuoteButton(
    post: Post,
    onAction: (PostAction) -> Unit,
    areCountsBadged: Boolean,
    modifier: Modifier = Modifier,
) {
    val quotes = post.quotesCount
    GlyphButton(
        glyph = Glyph.Quote,
        label = countedLabel(stringResource(R.string.post_quote), quotes, areCountsBadged),
        onClick = { onAction(PostAction.Quote) },
        modifier = modifier,
        count = quotes,
        isCountBadged = areCountsBadged,
        isLit = quotes != null && quotes > 0,
        onLongClick = { onAction(PostAction.OpenEngagement(kind = EngagementKind.Quotes)) },
        longClickLabel = stringResource(R.string.post_quoted_by),
    )
}

/** The react button and, while it is open, the emoji picker whose pick becomes a reaction. */
@Composable
private fun ReactButton(
    isCustomAllowed: Boolean,
    onAction: (PostAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    var isPickerOpen by rememberSaveable { mutableStateOf(false) }
    GlyphButton(
        glyph = Glyph.React,
        label = stringResource(R.string.post_react),
        onClick = { isPickerOpen = true },
        modifier = modifier,
    )
    if (isPickerOpen) {
        EmojiPickerSheet(
            onPick = { choice ->
                isPickerOpen = false
                onAction(PostAction.ToggleReaction(emoji = choice.emoji, url = choice.url))
            },
            onDismiss = { isPickerOpen = false },
            isCustomAllowed = isCustomAllowed,
            isRemoteAllowed = isCustomAllowed,
        )
    }
}

/** Whether the post may be boosted: not when only followers or the mentioned accounts may see it. */
internal fun Post.isBoostable(): Boolean = visibility != Visibility.Direct && visibility != Visibility.FollowersOnly

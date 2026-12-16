package zone.thewired.droid.feature.profile

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import zone.thewired.droid.core.designsystem.component.BracketButton
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.model.Author
import zone.thewired.droid.core.richtext.RichTextParser
import zone.thewired.droid.core.ui.post.label
import zone.thewired.droid.core.ui.richtext.RichContent
import zone.thewired.droid.core.ui.richtext.RichText
import zone.thewired.droid.core.ui.text.EmojiSet
import zone.thewired.droid.core.ui.text.EmojiText

/** The space beside the header's text. */
private val HEADER_PADDING = 12.dp

/** The gap between the parts of the header. */
private val HEADER_GAP = 8.dp

/** What to call [this] author: the display name, or the handle when there is none. */
internal fun Author.shownName(): String = displayName.ifBlank { handle.toString() }

/** [html] as rich content, with the custom emoji of [author] drawn inline. */
@Composable
internal fun rememberRichContent(
    html: String,
    author: Author,
): RichContent =
    remember(html, author.emojis) {
        RichContent(RichTextParser.parse(html, author.emojis.associate { it.shortcode to it.url }))
    }

/**
 * The top of the profile screen for [state]: a note while it loads, the failure with a retry button,
 * or the header image, the names, the bio, the fields, the counts, the relationship line, the row of
 * action glyphs and, for staff on another account, the `[moderate]` button.
 */
@Composable
internal fun ProfileHeader(
    state: ProfileHeaderState,
    actions: ProfileActions,
    modifier: Modifier = Modifier,
) {
    if (state is ProfileHeaderState.Loaded) {
        ProfileLoaded(state = state, actions = actions, modifier = modifier)
    } else if (state is ProfileHeaderState.Failed) {
        ProfileFailure(state = state, onRetry = actions.onRetry, modifier = modifier)
    } else {
        Text(
            text = stringResource(R.string.profile_loading),
            modifier = modifier.padding(HEADER_PADDING),
            color = WiredTheme.colors.dim,
            style = MaterialTheme.typography.labelLarge,
        )
    }
}

/** The failure of [state] in words, with a button that loads the profile again. */
@Composable
private fun ProfileFailure(
    state: ProfileHeaderState.Failed,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.padding(HEADER_PADDING), verticalArrangement = Arrangement.spacedBy(HEADER_GAP)) {
        Text(
            text = stringResource(R.string.profile_failed, state.error.label()),
            color = WiredTheme.colors.error,
            style = MaterialTheme.typography.labelLarge,
        )
        BracketButton(label = stringResource(R.string.profile_retry), onClick = onRetry)
    }
}

/**
 * The loaded profile of [state]: the banner, then the details under it and a divider. The details
 * include the latest listens under the counts, with a button that opens all of them, when there are
 * any, and, last, the relationship line of another account and the row of action glyphs.
 */
@Composable
private fun ProfileLoaded(
    state: ProfileHeaderState.Loaded,
    actions: ProfileActions,
    modifier: Modifier = Modifier,
) {
    val profile = state.profile
    val followable = state.relationship.takeUnless { state.isSelf }
    Column(modifier = modifier.fillMaxWidth()) {
        ProfileBanner(profile = profile, onOpenImage = actions.onOpenImage)
        Column(
            modifier = Modifier.padding(horizontal = HEADER_PADDING),
            verticalArrangement = Arrangement.spacedBy(HEADER_GAP),
        ) {
            ProfileNames(author = profile.author)
            if (profile.note.isNotBlank()) {
                RichText(
                    content = rememberRichContent(html = profile.note, author = profile.author),
                    onLinkClick = actions.onLinkClick,
                )
            }
            ProfileFields(profile = profile, onLinkClick = actions.onLinkClick)
            ProfileCounts(profile = profile, onOpenFollowList = actions.onOpenFollowList)
            if (state.listens.isNotEmpty()) {
                ProfileListens(
                    listens = RecentListens(state.listens),
                    onLinkClick = actions.onLinkClick,
                    onOpenAll = actions.onOpenListens,
                )
            }
            if (followable != null) {
                ProfileRelationship(
                    relationship = followable,
                    handle = profile.author.handle.toString(),
                    isBusy = state.isFollowBusy,
                    actions = actions,
                )
            }
            ProfileActionRow(state = state, actions = actions)
            ProfileModerateButton(isSelf = state.isSelf, onModerate = actions.onModerate)
        }
        HorizontalDivider(color = WiredTheme.colors.borderIdle)
    }
}

/** The display name in the body face, the handle under it and the bot and locked markers. */
@Composable
private fun ProfileNames(
    author: Author,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        EmojiText(
            text = author.shownName(),
            emojis = remember(author.emojis) { EmojiSet(author.emojis) },
            color = WiredTheme.colors.foreground,
            fontWeight = FontWeight.Bold,
            style = MaterialTheme.typography.bodyLarge,
        )
        Text(
            text = author.handle.toString(),
            color = WiredTheme.colors.dim,
            style = MaterialTheme.typography.labelMedium,
        )
        if (author.isBot || author.isLocked) {
            Row(horizontalArrangement = Arrangement.spacedBy(HEADER_GAP)) {
                if (author.isBot) Marker(text = stringResource(R.string.profile_bot))
                if (author.isLocked) Marker(text = stringResource(R.string.profile_locked))
            }
        }
    }
}

/** One word that says something about the account, such as that it is a bot. */
@Composable
private fun Marker(
    text: String,
    modifier: Modifier = Modifier,
) {
    Text(
        text = text,
        modifier = modifier,
        color = WiredTheme.colors.accent,
        style = MaterialTheme.typography.labelMedium,
    )
}

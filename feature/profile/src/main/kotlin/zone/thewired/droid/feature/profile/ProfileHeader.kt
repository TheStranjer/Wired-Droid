package zone.thewired.droid.feature.profile

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import zone.thewired.droid.core.designsystem.component.BracketButton
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.model.Author
import zone.thewired.droid.core.model.Profile
import zone.thewired.droid.core.model.Relationship
import zone.thewired.droid.core.richtext.RichTextParser
import zone.thewired.droid.core.ui.post.label
import zone.thewired.droid.core.ui.richtext.RichContent
import zone.thewired.droid.core.ui.richtext.RichLink
import zone.thewired.droid.core.ui.richtext.RichText
import zone.thewired.droid.core.ui.text.EmojiSet
import zone.thewired.droid.core.ui.text.EmojiText

/** The space beside the header's text. */
private val HEADER_PADDING = 12.dp

/** The gap between the parts of the header. */
private val HEADER_GAP = 8.dp

/** The gap between a count and the separator beside it. */
private val COUNT_GAP = 6.dp

/** The decoration between two counts; layout, not a translated string. */
private const val COUNT_SEPARATOR = "·"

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
 * or the header image, the names, the bio, the fields, the counts and the follow, message, mention and
 * more buttons.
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
 * any, and, when the account has a web address, a button that opens it in the browser.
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
        ProfileBanner(profile = profile)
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
                ProfileContactRow(followable = followable, state = state, actions = actions)
            }
            if (state.isSelf) {
                BracketButton(label = stringResource(R.string.profile_edit), onClick = actions.onEditProfile)
            }
            profile.url?.let { url ->
                BracketButton(
                    label = stringResource(R.string.profile_open_in_browser),
                    onClick = { actions.onLinkClick(RichLink.Url(url = url)) },
                )
            }
        }
        HorizontalDivider(color = WiredTheme.colors.borderIdle)
    }
}

/**
 * What the reader can do with another account: follow it, as [followable] stands, write to it directly,
 * mention it in a post, or mute or block it from a menu. Where the screen is too narrow for all of them,
 * the row wraps.
 */
@Composable
private fun ProfileContactRow(
    followable: Relationship,
    state: ProfileHeaderState.Loaded,
    actions: ProfileActions,
    modifier: Modifier = Modifier,
) {
    val handle =
        state.profile.author.handle
            .toString()
    FlowRow(modifier = modifier, horizontalArrangement = Arrangement.spacedBy(HEADER_GAP)) {
        ProfileFollow(
            relationship = followable,
            handle = handle,
            isBusy = state.isFollowBusy,
            onToggle = actions.onToggleFollow,
        )
        BracketButton(
            label = stringResource(R.string.profile_message),
            onClick = { actions.onMessage(handle) },
        )
        BracketButton(
            label = stringResource(R.string.profile_mention),
            onClick = { actions.onMention(handle) },
        )
        ProfileMenu(relationship = followable, handle = handle, isBusy = state.isFollowBusy, actions = actions)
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

/**
 * How many posts the account wrote and how many accounts it follows and is followed by; the last two
 * open their lists through [onOpenFollowList].
 */
@Composable
private fun ProfileCounts(
    profile: Profile,
    onOpenFollowList: (FollowListKind) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(COUNT_GAP),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Count(plural = R.plurals.profile_posts, count = profile.postsCount)
        CountSeparator()
        Count(
            plural = R.plurals.profile_following,
            count = profile.followingCount,
            onClick = { onOpenFollowList(FollowListKind.Following) },
            clickLabel = stringResource(R.string.profile_open_following),
        )
        CountSeparator()
        Count(
            plural = R.plurals.profile_followers,
            count = profile.followersCount,
            onClick = { onOpenFollowList(FollowListKind.Followers) },
            clickLabel = stringResource(R.string.profile_open_followers),
        )
    }
}

/**
 * One count, worded by the plural resource [plural] for [count]. With [onClick] it is a button in the
 * accent colour, whose action screen readers call [clickLabel].
 */
@Composable
private fun Count(
    plural: Int,
    count: Int,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    clickLabel: String? = null,
) {
    val tap =
        if (onClick == null) {
            Modifier
        } else {
            Modifier
                .clickable(onClickLabel = clickLabel, role = Role.Button, onClick = onClick)
                .minimumInteractiveComponentSize()
        }
    Text(
        text = pluralStringResource(id = plural, count = count, count),
        modifier = modifier.then(tap),
        color = if (onClick == null) WiredTheme.colors.dim else WiredTheme.colors.accent,
        style = MaterialTheme.typography.labelMedium,
    )
}

/** The dot between two counts; decoration, so screen readers skip it. */
@Composable
private fun CountSeparator(modifier: Modifier = Modifier) {
    Text(
        text = COUNT_SEPARATOR,
        modifier = modifier.clearAndSetSemantics { },
        color = WiredTheme.colors.dim,
        style = MaterialTheme.typography.labelMedium,
    )
}

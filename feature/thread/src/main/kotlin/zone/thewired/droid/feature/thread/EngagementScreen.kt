package zone.thewired.droid.feature.thread

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.unit.dp
import zone.thewired.droid.core.designsystem.component.BracketButton
import zone.thewired.droid.core.designsystem.component.ErrorBanner
import zone.thewired.droid.core.designsystem.component.ScreenHeader
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.model.CustomEmoji
import zone.thewired.droid.core.model.EngagementKind
import zone.thewired.droid.core.model.Reaction
import zone.thewired.droid.core.model.spokenName
import zone.thewired.droid.core.ui.account.AccountRow
import zone.thewired.droid.core.ui.post.ListFailure
import zone.thewired.droid.core.ui.post.label
import zone.thewired.droid.core.ui.text.EmojiSet
import zone.thewired.droid.core.ui.text.EmojiText
import zone.thewired.droid.core.ui.R as UiR

/** The space around the progress bar and beside the rows that are not accounts. */
private val SCREEN_PADDING = 12.dp

/** The space above and below an emoji heading. */
private val HEADING_PADDING = 8.dp

/** The gap between a custom emoji's image, its shortcode and its count. */
private val SHORTCODE_GAP = 6.dp

/** The key of the row below the accounts. */
private const val FOOTER_KEY = "footer"

/**
 * The accounts behind one [kind] of engagement with a post: a heading with a back button, then the
 * accounts, those of a reaction list under a heading per emoji. While [state] is loading it shows a
 * progress bar, and when it failed the reason with a retry button. Pulled down, it fetches the
 * accounts again; a failed refresh shows a banner above them. What the reader asks for goes through
 * [actions].
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
public fun EngagementScreen(
    state: EngagementUiState,
    kind: EngagementKind,
    actions: EngagementActions,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxSize().background(WiredTheme.colors.background)) {
        ScreenHeader(title = stringResource(kind.titleRes()), onBack = actions.onBack)
        if (state is EngagementUiState.Loaded) {
            PullToRefreshBox(
                isRefreshing = state.isRefreshing,
                onRefresh = actions.onRefresh,
                modifier = Modifier.weight(1f),
            ) {
                Column {
                    state.refreshError?.let { error ->
                        ErrorBanner(
                            message = stringResource(UiR.string.list_refresh_failed, error.label()),
                            onRetry = actions.onRefresh,
                        )
                    }
                    EngagementList(
                        state = state,
                        onOpenProfile = actions.onOpenProfile,
                        onLoadMore = actions.onLoadMore,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        } else if (state is EngagementUiState.Failed) {
            ListFailure(error = state.error, onRetry = actions.onRetry)
        } else {
            LoadingBar()
        }
    }
}

/** The title of the list of this kind of engagement. */
@StringRes
private fun EngagementKind.titleRes(): Int =
    when (this) {
        EngagementKind.Favourites -> R.string.engagement_favourites
        EngagementKind.Boosts -> R.string.engagement_boosts
        EngagementKind.Quotes -> R.string.engagement_quotes
        EngagementKind.Reactions -> R.string.engagement_reactions
    }

/** The accounts that arrived, or a line saying there are none. */
@Composable
private fun EngagementList(
    state: EngagementUiState.Loaded,
    onOpenProfile: (accountId: String) -> Unit,
    onLoadMore: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (state.groups.all { it.accounts.isEmpty() }) {
        // A list of one line, because the pull to refresh gesture needs something that scrolls.
        LazyColumn(modifier = modifier.fillMaxSize()) {
            item {
                Text(
                    text = stringResource(R.string.engagement_empty),
                    modifier = Modifier.padding(horizontal = SCREEN_PADDING),
                    color = WiredTheme.colors.dim,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
    } else {
        LazyColumn(modifier = modifier.fillMaxWidth()) {
            state.groups.forEach { engagementGroup(group = it, onOpenProfile = onOpenProfile) }
            item(key = FOOTER_KEY) { EngagementFooter(state = state, onLoadMore = onLoadMore) }
        }
    }
}

/** Adds the rows of [group]: the heading of its emoji, if it has one, then a row per account. */
private fun LazyListScope.engagementGroup(
    group: EngagementGroup,
    onOpenProfile: (accountId: String) -> Unit,
) {
    val reaction = group.reaction
    if (reaction != null) {
        item(key = "h:${reaction.emoji}") { ReactionHeading(reaction = reaction) }
    }
    items(items = group.accounts, key = { "${reaction?.emoji.orEmpty()}:${it.id}" }) { account ->
        AccountRow(account = account, onClick = { onOpenProfile(account.id) })
    }
}

/** The emoji and count of [reaction] above its accounts; a screen reader hears them as one heading. */
@Composable
private fun ReactionHeading(
    reaction: Reaction,
    modifier: Modifier = Modifier,
) {
    val description = stringResource(R.string.engagement_reaction, reaction.spokenName, reaction.count)
    Box(
        modifier =
            modifier
                .fillMaxWidth()
                .padding(horizontal = SCREEN_PADDING, vertical = HEADING_PADDING)
                .clearAndSetSemantics {
                    contentDescription = description
                    heading()
                },
    ) {
        ReactionHeadingLabel(reaction = reaction)
    }
}

/** A Unicode emoji as text then the count; a custom emoji as its image, its full shortcode, then the count. */
@Composable
private fun ReactionHeadingLabel(
    reaction: Reaction,
    modifier: Modifier = Modifier,
) {
    val url = reaction.url
    if (url == null) {
        Text(
            text = "${reaction.emoji} ${reaction.count}",
            modifier = modifier,
            color = WiredTheme.colors.accent,
            style = MaterialTheme.typography.labelLarge,
        )
    } else {
        val emojis =
            remember(key1 = reaction.emoji, key2 = url) {
                EmojiSet(listOf(CustomEmoji(shortcode = reaction.emoji, url = url)))
            }
        Row(
            modifier = modifier,
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(SHORTCODE_GAP),
        ) {
            EmojiText(
                text = ":${reaction.emoji}:",
                emojis = emojis,
                style = MaterialTheme.typography.labelLarge,
                color = WiredTheme.colors.accent,
            )
            Text(
                text = reaction.shownShortcode().orEmpty(),
                modifier = Modifier.weight(weight = 1f, fill = false),
                color = WiredTheme.colors.dim,
                style = MaterialTheme.typography.labelMedium,
            )
            Text(
                text = reaction.count.toString(),
                color = WiredTheme.colors.accent,
                style = MaterialTheme.typography.labelLarge,
            )
        }
    }
}

/** What follows the accounts: the next page on its way, why it failed, or a button asking for it. */
@Composable
private fun EngagementFooter(
    state: EngagementUiState.Loaded,
    onLoadMore: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val error = state.moreError
    Box(modifier = modifier.fillMaxWidth()) {
        if (state.isLoadingMore) {
            LoadingBar()
        } else if (error != null) {
            ListFailure(error = error, onRetry = onLoadMore)
        } else if (state.hasMore) {
            BracketButton(
                label = stringResource(R.string.engagement_more),
                onClick = onLoadMore,
                modifier = Modifier.padding(horizontal = SCREEN_PADDING),
            )
        }
    }
}

/** A progress bar across the screen. */
@Composable
private fun LoadingBar(modifier: Modifier = Modifier) {
    LinearProgressIndicator(
        modifier = modifier.fillMaxWidth().padding(SCREEN_PADDING),
        color = WiredTheme.colors.accent,
        trackColor = WiredTheme.colors.borderIdle,
    )
}

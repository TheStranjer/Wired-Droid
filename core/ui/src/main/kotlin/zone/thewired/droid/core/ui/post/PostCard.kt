package zone.thewired.droid.core.ui.post

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import zone.thewired.droid.core.designsystem.component.BracketButton
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.model.FilterAction
import zone.thewired.droid.core.model.FilterContext
import zone.thewired.droid.core.model.Post
import zone.thewired.droid.core.model.Quote
import zone.thewired.droid.core.model.filterIn
import zone.thewired.droid.core.richtext.RichTextParser
import zone.thewired.droid.core.ui.R
import zone.thewired.droid.core.ui.richtext.RichContent
import zone.thewired.droid.core.ui.richtext.RichText
import kotlin.time.Instant

/** The space around a card's content. */
private val CARD_PADDING = 12.dp

/** The gap between the parts of a card. */
private val CARD_GAP = 8.dp

/** The width of the divider under a card. */
private val DIVIDER_THICKNESS = 1.dp

/**
 * One post as a card: who boosted it, whom it replies to, who wrote it and when,
 * the author's latest listen when there is one, the text behind its content warning,
 * the media, the poll, the link card, the quoted post, the action buttons and the reactions. The
 * whole card is tappable ([PostAction.OpenThread]); every other tap is reported
 * through [onAction] and the screen decides what happens.
 * A post the Connected timeline picked starts with why.
 *
 * [now] is a parameter so the caller decides when ages tick. Set
 * [areAvatarsShown] or [isMediaShown] to false to honour the reader's
 * data-saving settings. [filterContext] is where the card is shown; a post one
 * of the reader's filters matches there is hidden or collapsed; null shows every
 * post in full. Without [areActionsShown] the card is a preview: no action
 * buttons, no reactions, and tapping it does nothing. Where [isNew], the header says
 * the reader has not seen the post before.
 */
@Composable
public fun PostCard(
    post: Post,
    now: Instant,
    onAction: (PostAction) -> Unit,
    modifier: Modifier = Modifier,
    areAvatarsShown: Boolean = true,
    isMediaShown: Boolean = true,
    filterContext: FilterContext? = null,
    areActionsShown: Boolean = true,
    isNew: Boolean = false,
) {
    val filter = filterContext?.let { post.filterIn(it) }
    var isShownAnyway by rememberSaveable(post.id) { mutableStateOf(false) }
    when {
        filter == null || isShownAnyway -> {
            PostCardContent(
                post = post,
                now = now,
                onAction = onAction,
                modifier = modifier,
                areAvatarsShown = areAvatarsShown,
                isMediaShown = isMediaShown,
                areActionsShown = areActionsShown,
                isNew = isNew,
            )
        }

        filter.action == FilterAction.Warn -> {
            FilteredPostNotice(title = filter.title, onShow = { isShownAnyway = true }, modifier = modifier)
        }
    }
}

/** The card itself, with every part of [post]. */
@Composable
private fun PostCardContent(
    post: Post,
    now: Instant,
    onAction: (PostAction) -> Unit,
    modifier: Modifier = Modifier,
    areAvatarsShown: Boolean = true,
    isMediaShown: Boolean = true,
    areActionsShown: Boolean = true,
    isNew: Boolean = false,
) {
    var isRevealed by rememberSaveable(post.id) { mutableStateOf(false) }
    val hasWarning = post.spoilerText.isNotBlank()
    val tap = if (areActionsShown) Modifier.clickable { onAction(PostAction.OpenThread) } else Modifier
    Column(modifier = modifier.fillMaxWidth().then(tap)) {
        Column(
            modifier = Modifier.padding(CARD_PADDING),
            verticalArrangement = Arrangement.spacedBy(CARD_GAP),
        ) {
            ConnectedReasonLine(reasons = ConnectedReasons(post.connectedReasons))
            post.boost?.let { boost ->
                BoostLine(booster = boost.by, onClick = { onAction(PostAction.OpenAuthor(boost.by)) })
            }
            if (post.replyToId != null) ReplyLine(target = post.replyTo)
            PostHeader(
                post = post,
                now = now,
                areAvatarsShown = areAvatarsShown,
                onAction = onAction,
                isNew = isNew,
            )
            post.authorListen?.let { ListenLine(listen = it, now = now, onAction = onAction) }
            if (hasWarning) {
                ContentWarning(
                    text = post.spoilerText,
                    isRevealed = isRevealed,
                    onToggle = { isRevealed = !isRevealed },
                )
            }
            if (!hasWarning || isRevealed) {
                PostBody(post = post, now = now, isMediaShown = isMediaShown, onAction = onAction)
            }
            if (areActionsShown) {
                PostActions(post = post, onAction = onAction)
                PostReactions(post = post, onAction = onAction)
            }
        }
        HorizontalDivider(thickness = DIVIDER_THICKNESS, color = WiredTheme.colors.borderIdle)
    }
}

/** The content warning [text] and the button that shows or hides what it covers. */
@Composable
private fun ContentWarning(
    text: String,
    isRevealed: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        Text(
            text = text,
            color = WiredTheme.colors.foreground,
            style = MaterialTheme.typography.bodyMedium,
        )
        BracketButton(
            label = stringResource(if (isRevealed) R.string.post_show_less else R.string.post_show_more),
            onClick = onToggle,
        )
    }
}

/** What a content warning hides: the text, the media, the poll, the link card and the quote of [post]. */
@Composable
private fun PostBody(
    post: Post,
    now: Instant,
    isMediaShown: Boolean,
    onAction: (PostAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val content = rememberPostContent(post)
    val shownCard = remember(post.card, post.content, post.quote) { post.shownCard() }
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(CARD_GAP)) {
        RichText(content = content, onLinkClick = { onAction(PostAction.OpenLink(it)) })
        if (post.media.isNotEmpty()) {
            if (isMediaShown) {
                PostMedia(post = post, onAction = onAction)
            } else {
                HiddenMedia(post = post, onAction = onAction)
            }
        }
        post.poll?.let { PollBlock(poll = it, onAction = onAction) }
        shownCard?.takeIf { it.hasText() }?.let {
            LinkCardBlock(card = it, isMediaShown = isMediaShown, isSensitive = post.isSensitive, onAction = onAction)
        }
        post.quote?.let { QuoteBlock(quote = it, now = now, onAction = onAction) }
    }
}

/** [post]'s HTML parsed into rich text, redone only when its content or emoji change. */
@Composable
internal fun rememberPostContent(post: Post): RichContent =
    remember(post.content, post.emojis, post.quote) {
        RichContent(
            RichTextParser.parse(
                html = post.content,
                emojis = post.emojis.associate { it.shortcode to it.url },
                isQuoteFallbackHidden = post.quote is Quote.Shown,
            ),
        )
    }

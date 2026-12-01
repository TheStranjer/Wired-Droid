package zone.thewired.droid.core.ui.post

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import zone.thewired.droid.core.designsystem.component.Avatar
import zone.thewired.droid.core.designsystem.component.RelativeTime
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.model.Post
import zone.thewired.droid.core.model.Quote
import zone.thewired.droid.core.ui.R
import zone.thewired.droid.core.ui.richtext.RichText
import zone.thewired.droid.core.ui.text.EmojiSet
import zone.thewired.droid.core.ui.text.EmojiText
import kotlin.time.Instant

/** The corner radius of the quote's box. */
private val QUOTE_CORNER = 4.dp

/** The width of the quote's border. */
private val QUOTE_BORDER = 1.dp

/** The space between the quote's border and what it holds. */
private val QUOTE_PADDING = 8.dp

/** The gap between the parts of the quote. */
private val QUOTE_GAP = 4.dp

/** The gap between the avatar, the name and the time in the quote's header. */
private val QUOTE_HEADER_GAP = 6.dp

/** The size of the quoted author's avatar. */
private val QUOTE_AVATAR_SIZE = 24.dp

/** The most lines of the quoted text that are drawn. */
private const val QUOTE_MAX_LINES = 6

/** What [quote] holds, under the quoting post's text: the quoted post as a small card, or a line saying why not. */
@Composable
internal fun QuoteBlock(
    quote: Quote,
    now: Instant,
    onAction: (PostAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    when {
        quote is Quote.Shown -> ShownQuote(post = quote.post, now = now, onAction = onAction, modifier = modifier)
        quote == Quote.Pending -> QuoteNote(text = stringResource(R.string.post_quote_pending), modifier = modifier)
        quote == Quote.Removed -> QuoteNote(text = stringResource(R.string.post_quote_removed), modifier = modifier)
        else -> QuoteNote(text = stringResource(R.string.post_quote_hidden), modifier = modifier)
    }
}

/** A bordered box with the single dim line [text], for a quote that can't be shown. */
@Composable
private fun QuoteNote(
    text: String,
    modifier: Modifier = Modifier,
) {
    Text(
        text = text,
        modifier = modifier.quoteBox(WiredTheme.colors.borderIdle).padding(QUOTE_PADDING),
        color = WiredTheme.colors.dim,
        style = MaterialTheme.typography.labelMedium,
    )
}

/** The rounded box, bordered in [color], that surrounds a quote. */
private fun Modifier.quoteBox(color: Color): Modifier =
    fillMaxWidth().border(width = QUOTE_BORDER, color = color, shape = RoundedCornerShape(QUOTE_CORNER))

/** The quoted [post] as one tappable card that sends [PostAction.OpenQuoted]; TalkBack reads it as one node. */
@Composable
private fun ShownQuote(
    post: Post,
    now: Instant,
    onAction: (PostAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val label = stringResource(R.string.post_quote_label, post.author.shownName())
    Column(
        modifier =
            modifier
                .quoteBox(WiredTheme.colors.borderIdle)
                .clickable(role = Role.Button) { onAction(PostAction.OpenQuoted(postId = post.id)) }
                .semantics(mergeDescendants = true) { contentDescription = label }
                .padding(QUOTE_PADDING),
        verticalArrangement = Arrangement.spacedBy(QUOTE_GAP),
    ) {
        QuoteHeader(post = post, now = now)
        QuoteBody(post = post, onAction = onAction)
    }
}

/** The quoted author's avatar, name and handle, and the age of [post]. */
@Composable
private fun QuoteHeader(
    post: Post,
    now: Instant,
    modifier: Modifier = Modifier,
) {
    val author = post.author
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(QUOTE_HEADER_GAP),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Avatar(url = author.avatarUrl, contentDescription = null, size = QUOTE_AVATAR_SIZE)
        EmojiText(
            text = author.shownName(),
            emojis = EmojiSet(author.emojis),
            color = WiredTheme.colors.foreground,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            style = MaterialTheme.typography.labelLarge,
        )
        Text(
            text = author.handle.toString(),
            modifier = Modifier.weight(1f),
            color = WiredTheme.colors.dim,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            style = MaterialTheme.typography.labelSmall,
        )
        RelativeTime(then = post.createdAt, now = now)
    }
}

/** The quoted text, or its content warning instead (never revealed here), and a line counting its media. */
@Composable
private fun QuoteBody(
    post: Post,
    onAction: (PostAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(QUOTE_GAP)) {
        if (post.spoilerText.isNotBlank()) {
            Text(
                text = post.spoilerText,
                color = WiredTheme.colors.foreground,
                maxLines = QUOTE_MAX_LINES,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.bodyMedium,
            )
        } else {
            val content = rememberPostContent(post)
            RichText(
                content = content,
                onLinkClick = { onAction(PostAction.OpenLink(it)) },
                maxLines = QUOTE_MAX_LINES,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        if (post.media.isNotEmpty()) {
            val count = post.media.size
            Text(
                text = pluralStringResource(R.plurals.post_quote_media, count, count),
                color = WiredTheme.colors.dim,
                style = MaterialTheme.typography.labelMedium,
            )
        }
    }
}

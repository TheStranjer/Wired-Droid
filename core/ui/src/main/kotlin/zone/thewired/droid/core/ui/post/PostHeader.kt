package zone.thewired.droid.core.ui.post

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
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
import zone.thewired.droid.core.model.Author
import zone.thewired.droid.core.model.Handle
import zone.thewired.droid.core.model.Post
import zone.thewired.droid.core.ui.R
import zone.thewired.droid.core.ui.text.EmojiSet
import zone.thewired.droid.core.ui.text.EmojiText
import zone.thewired.droid.core.ui.text.TemplateEmojiText
import kotlin.time.Instant

/** The gap between the avatar, the names and the time. */
private val HEADER_GAP = 8.dp

/** The gap between the edited marker and the time. */
private val EDITED_GAP = 4.dp

/** The glyph that marks a boost. */
private const val BOOST_GLYPH = "↻"

/** The glyph that marks a reply. */
private const val REPLY_GLYPH = "↳"

/** What to call [this] author: the display name, or the handle when there is none. */
internal fun Author.shownName(): String = displayName.ifBlank { handle.toString() }

/** The line above a boosted post that says who boosted it; tapping it calls [onClick] to open the booster. */
@Composable
internal fun BoostLine(
    booster: Author,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val openLabel = stringResource(R.string.post_open_profile)
    TemplateEmojiText(
        template = "$BOOST_GLYPH " + stringResource(R.string.post_boosted_by),
        argument = booster.shownName(),
        emojis = EmojiSet(booster.emojis),
        argumentColor = WiredTheme.colors.foreground,
        modifier =
            modifier
                .minimumInteractiveComponentSize()
                .clickable(onClickLabel = openLabel, role = Role.Button, onClick = onClick),
        color = WiredTheme.colors.dim,
        style = MaterialTheme.typography.labelMedium,
    )
}

/** The line above a reply that says whom it answers: [target]'s handle, or only that it is a reply when null. */
@Composable
internal fun ReplyLine(
    target: Handle?,
    modifier: Modifier = Modifier,
) {
    if (target == null) {
        Text(
            text = "$REPLY_GLYPH " + stringResource(R.string.post_replying),
            modifier = modifier,
            color = WiredTheme.colors.dim,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            style = MaterialTheme.typography.labelMedium,
        )
    } else {
        TemplateEmojiText(
            template = "$REPLY_GLYPH " + stringResource(R.string.post_replying_to),
            argument = target.toString(),
            emojis = EmojiSet(emptyList()),
            argumentColor = WiredTheme.colors.foreground,
            modifier = modifier,
            color = WiredTheme.colors.dim,
            style = MaterialTheme.typography.labelMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * The author's avatar (when [areAvatarsShown]), name and handle, and the age
 * of [post]. Tapping the avatar, the name or the handle sends [PostAction.OpenAuthor].
 * Where [isNew], a `new` label follows the age.
 */
@Composable
internal fun PostHeader(
    post: Post,
    now: Instant,
    areAvatarsShown: Boolean,
    onAction: (PostAction) -> Unit,
    modifier: Modifier = Modifier,
    isNew: Boolean = false,
) {
    val author = post.author
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(HEADER_GAP),
    ) {
        if (areAvatarsShown) {
            Avatar(
                url = author.avatarUrl,
                contentDescription = author.shownName(),
                modifier =
                    Modifier
                        .minimumInteractiveComponentSize()
                        .clickable(role = Role.Button) { onAction(PostAction.OpenAuthor(author)) },
            )
        }
        val openLabel = stringResource(R.string.post_open_profile)
        Column(
            modifier =
                Modifier
                    .weight(1f)
                    .clickable(
                        onClickLabel = openLabel,
                        role = Role.Button,
                    ) { onAction(PostAction.OpenAuthor(author)) },
        ) {
            EmojiText(
                text = author.shownName(),
                emojis = EmojiSet(author.emojis),
                color = WiredTheme.colors.foreground,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.bodyLarge,
            )
            Text(
                text = author.handle.toString(),
                color = WiredTheme.colors.dim,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.labelMedium,
            )
        }
        PostTime(post = post, now = now, isNew = isNew)
    }
}

/**
 * The age of [post] and, when it was edited, the dim `edited` marker beside it. Where [isNew], the `new` label
 * comes after the age.
 */
@Composable
private fun PostTime(
    post: Post,
    now: Instant,
    modifier: Modifier = Modifier,
    isNew: Boolean = false,
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(EDITED_GAP),
    ) {
        if (post.editedAt != null) {
            Text(
                text = stringResource(R.string.post_edited),
                color = WiredTheme.colors.dim,
                style = MaterialTheme.typography.labelSmall,
            )
        }
        RelativeTime(then = post.createdAt, now = now)
        if (isNew) NewLabel()
    }
}

/** The `new` label of a post the reader has not seen before. */
@Composable
private fun NewLabel(modifier: Modifier = Modifier) {
    val description = stringResource(R.string.post_new_description)
    Text(
        text = stringResource(R.string.post_new),
        modifier = modifier.semantics { contentDescription = description },
        color = WiredTheme.colors.accent,
        style = MaterialTheme.typography.labelSmall,
    )
}

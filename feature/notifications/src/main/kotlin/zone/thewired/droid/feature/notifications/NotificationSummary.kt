package zone.thewired.droid.feature.notifications

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import zone.thewired.droid.core.designsystem.component.Avatar
import zone.thewired.droid.core.designsystem.component.RelativeTime
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.model.Author
import zone.thewired.droid.core.model.CustomEmoji
import zone.thewired.droid.core.model.Notification
import zone.thewired.droid.core.model.NotificationType
import zone.thewired.droid.core.model.Reaction
import zone.thewired.droid.core.ui.text.EmojiSet
import zone.thewired.droid.core.ui.text.EmojiText
import kotlin.time.Instant

/** The space around the summary line. */
private val SUMMARY_PADDING = 12.dp

/** The gap between the glyph, the sentence and the time. */
private val SUMMARY_GAP = 8.dp

/** The side of the actor's avatar in a summary line. */
private val SUMMARY_AVATAR_SIZE = 24.dp

/** The test tag of every avatar that shows the actor of a notification. */
internal const val ACTOR_AVATAR_TAG = "notification_actor_avatar"

/** The glyph shown for a notification type that has none of its own. */
private const val OTHER_GLYPH = "·"

/** The types whose sentence does not name the actor. */
private val ANONYMOUS_TYPES: Set<NotificationType> = setOf(NotificationType.PollEnded, NotificationType.Other)

/** The glyph of each type, except reactions, which show their emoji. */
private val GLYPHS: Map<NotificationType, String> =
    mapOf(
        NotificationType.Mention to "@",
        NotificationType.Boost to "↻",
        NotificationType.Favourite to "★",
        NotificationType.Follow to "+",
        NotificationType.FollowRequest to "?",
        NotificationType.PollEnded to "▣",
        NotificationType.PostEdited to "✎",
        NotificationType.NewPost to "▶",
        NotificationType.Quote to "❝",
        NotificationType.ChatMention to "✉",
        NotificationType.Other to OTHER_GLYPH,
    )

/** The sentence of each type, except reactions, which have a second argument. */
private val SENTENCES: Map<NotificationType, Int> =
    mapOf(
        NotificationType.Mention to R.string.notif_mention,
        NotificationType.Boost to R.string.notif_boost,
        NotificationType.Favourite to R.string.notif_favourite,
        NotificationType.Follow to R.string.notif_follow,
        NotificationType.FollowRequest to R.string.notif_follow_request,
        NotificationType.PollEnded to R.string.notif_poll,
        NotificationType.PostEdited to R.string.notif_edit,
        NotificationType.NewPost to R.string.notif_post,
        NotificationType.Quote to R.string.notif_quote,
        NotificationType.ChatMention to R.string.notif_chat,
        NotificationType.Other to R.string.notif_other,
    )

/** The sentence of each type that servers group, naming the first account and how many others. */
private val GROUP_SENTENCES: Map<NotificationType, Int> =
    mapOf(
        NotificationType.Follow to R.plurals.notif_follow_group,
        NotificationType.Boost to R.plurals.notif_boost_group,
        NotificationType.Favourite to R.plurals.notif_favourite_group,
        NotificationType.Reaction to R.plurals.notif_reaction_group,
    )

/** What to call the account of this notification: its display name, or its handle when there is none. */
internal fun Author.actorName(): String = displayName.ifBlank { handle.toString() }

/** The decoration in front of the sentence: a symbol for the type, or the emoji of a reaction. */
internal fun Notification.glyph(): String =
    if (type == NotificationType.Reaction) {
        reaction?.emoji ?: OTHER_GLYPH
    } else {
        GLYPHS[type] ?: OTHER_GLYPH
    }

/** What the sentence shows for [this] reaction: `:shortcode:` for a custom emoji, the emoji itself otherwise. */
private fun Reaction.shown(): String = if (url != null) ":$emoji:" else emoji

/** The custom emoji the sentence may show: the actor's, plus the reacted emoji when it is a custom one. */
internal fun Notification.sentenceEmojis(): List<CustomEmoji> =
    account.emojis +
        listOfNotNull(
            reaction?.takeIf { it.url != null }?.let { CustomEmoji(shortcode = it.emoji, url = it.url.orEmpty()) },
        )

/** The sentence that says what happened and who did it; a row standing for [count] notifications names the others. */
@Composable
internal fun Notification.sentence(count: Int = 1): String = groupSentence(others = count - 1) ?: singleSentence()

/** The sentence naming the actor and [others] more, or null when there are none or the type has no such sentence. */
@Composable
private fun Notification.groupSentence(others: Int): String? {
    val res = GROUP_SENTENCES[type]
    val name = account.actorName()
    return when {
        others < 1 || res == null -> {
            null
        }

        type == NotificationType.Reaction -> {
            pluralStringResource(id = res, count = others, name, others, reaction?.shown().orEmpty())
        }

        else -> {
            pluralStringResource(id = res, count = others, name, others)
        }
    }
}

/** The sentence of one notification on its own. */
@Composable
private fun Notification.singleSentence(): String {
    val name = account.actorName()
    val res = SENTENCES[type] ?: R.string.notif_other
    return when {
        type == NotificationType.Reaction -> stringResource(R.string.notif_reaction, name, reaction?.shown().orEmpty())
        type in ANONYMOUS_TYPES -> stringResource(res)
        else -> stringResource(res, name)
    }
}

/** The decoration in front of the sentence: the emoji image of a custom reaction, else the type's glyph text. */
@Composable
private fun SummaryGlyph(
    notification: Notification,
    modifier: Modifier = Modifier,
) {
    val reaction = notification.reaction
    val url = reaction?.url
    if (reaction != null && url != null) {
        EmojiText(
            text = reaction.shown(),
            emojis = remember(reaction) { EmojiSet(listOf(CustomEmoji(shortcode = reaction.emoji, url = url))) },
            modifier = modifier.clearAndSetSemantics { },
            color = WiredTheme.colors.accent,
            style = MaterialTheme.typography.labelMedium,
        )
    } else {
        Text(
            text = notification.glyph(),
            modifier = modifier.clearAndSetSemantics { },
            color = WiredTheme.colors.accent,
            style = MaterialTheme.typography.labelMedium,
        )
    }
}

/**
 * One line that says what happened: a glyph, a sentence naming the actor, and how long ago it was.
 * The glyph only decorates, so screen readers hear the sentence. Unless the type is anonymous, the
 * actor's small avatar sits between the glyph and the sentence when [isAvatarShown].
 * [count] is how many notifications the row stands for.
 */
@Composable
internal fun NotificationSummary(
    notification: Notification,
    now: Instant,
    modifier: Modifier = Modifier,
    isAvatarShown: Boolean = true,
    count: Int = 1,
) {
    Row(
        modifier = modifier.padding(SUMMARY_PADDING),
        horizontalArrangement = Arrangement.spacedBy(SUMMARY_GAP),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SummaryGlyph(notification = notification)
        if (isAvatarShown && notification.type !in ANONYMOUS_TYPES) {
            Avatar(
                url = notification.account.avatarUrl,
                contentDescription = null,
                modifier = Modifier.testTag(ACTOR_AVATAR_TAG),
                size = SUMMARY_AVATAR_SIZE,
            )
        }
        EmojiText(
            text = notification.sentence(count),
            emojis = remember(notification) { EmojiSet(notification.sentenceEmojis()) },
            modifier = Modifier.weight(1f),
            color = WiredTheme.colors.foreground,
            style = MaterialTheme.typography.labelMedium,
        )
        RelativeTime(then = notification.createdAt, now = now)
    }
}

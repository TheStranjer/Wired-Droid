package zone.thewired.droid.feature.notifications

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import zone.thewired.droid.core.designsystem.component.Avatar
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.model.Author
import zone.thewired.droid.core.model.FilterAction
import zone.thewired.droid.core.model.FilterContext
import zone.thewired.droid.core.model.Notification
import zone.thewired.droid.core.model.NotificationType
import zone.thewired.droid.core.model.Post
import zone.thewired.droid.core.model.filterIn
import zone.thewired.droid.core.ui.post.PostAction
import zone.thewired.droid.core.ui.post.PostCard
import kotlin.time.Instant

/** The space around the text under a summary line. */
private val BODY_PADDING = 12.dp

/** The width of the divider under a row. */
private val DIVIDER_THICKNESS = 1.dp

/** How many lines of an excerpt are shown. */
private const val EXCERPT_LINES = 3

/** The types that show the account that caused them. */
private val FOLLOW_TYPES: Set<NotificationType> = setOf(NotificationType.Follow, NotificationType.FollowRequest)

/** The types that show a short excerpt of the post they are about. */
private val EXCERPT_TYPES: Set<NotificationType> =
    setOf(
        NotificationType.Boost,
        NotificationType.Favourite,
        NotificationType.Reaction,
        NotificationType.PollEnded,
        NotificationType.PostEdited,
        NotificationType.NewPost,
        NotificationType.Quote,
    )

/**
 * One notification. A mention shows the whole post as a card. Boosts, favourites, reactions, polls,
 * edits and new posts show a summary line and an excerpt of the post, which opens its thread. A follow
 * or a follow request shows the account, which opens its profile. Anything else is only a summary line.
 * [onAction] gets the post an action was taken on; [now] is a parameter so the caller decides when ages tick.
 * [count] is how many notifications of its kind the row stands for; above one the summary names how many others.
 * A follow request offers to answer it through [onAnswerFollowRequest]; [followAnswer] is how it was answered,
 * if it was.
 * One whose post a hiding filter of the reader's matches in notifications is not drawn at all, and a mention a
 * warning filter matches there has its card collapsed.
 */
@Composable
internal fun NotificationRow(
    notification: Notification,
    now: Instant,
    onAction: (Post, PostAction) -> Unit,
    onOpenAccount: (Author) -> Unit,
    modifier: Modifier = Modifier,
    count: Int = 1,
    followAnswer: FollowAnswer? = null,
    onAnswerFollowRequest: (Author, FollowAnswer) -> Unit = { _, _ -> },
) {
    val isHidden = notification.post?.filterIn(FilterContext.Notifications)?.action == FilterAction.Hide
    if (!isHidden) {
        NotificationRowContent(
            notification = notification,
            now = now,
            onAction = onAction,
            onOpenAccount = onOpenAccount,
            modifier = modifier,
            count = count,
            followAnswer = followAnswer,
            onAnswerFollowRequest = onAnswerFollowRequest,
        )
    }
}

/** The row of a notification no filter hides, with the same parameters as [NotificationRow]. */
@Composable
private fun NotificationRowContent(
    notification: Notification,
    now: Instant,
    onAction: (Post, PostAction) -> Unit,
    onOpenAccount: (Author) -> Unit,
    modifier: Modifier = Modifier,
    count: Int = 1,
    followAnswer: FollowAnswer? = null,
    onAnswerFollowRequest: (Author, FollowAnswer) -> Unit = { _, _ -> },
) {
    val post = notification.post
    val isCard = post != null && notification.type == NotificationType.Mention
    Column(modifier = modifier.fillMaxWidth()) {
        when {
            post != null && isCard -> {
                NotificationSummary(notification = notification, now = now, count = count)
                PostCard(
                    post = post,
                    now = now,
                    onAction = { action -> onAction(post, action) },
                    filterContext = FilterContext.Notifications,
                )
            }

            notification.type in FOLLOW_TYPES -> {
                AccountBody(
                    notification = notification,
                    now = now,
                    onOpenAccount = onOpenAccount,
                    count = count,
                    followAnswer = followAnswer,
                    onAnswerFollowRequest = onAnswerFollowRequest,
                )
            }

            post != null && notification.type in EXCERPT_TYPES -> {
                ExcerptBody(notification = notification, post = post, now = now, onAction = onAction, count = count)
            }

            else -> {
                NotificationSummary(notification = notification, now = now, count = count)
            }
        }
        if (!isCard) HorizontalDivider(thickness = DIVIDER_THICKNESS, color = WiredTheme.colors.borderIdle)
    }
}

/** The summary line and a short excerpt of [post]; tapping them opens its thread. */
@Composable
private fun ExcerptBody(
    notification: Notification,
    post: Post,
    now: Instant,
    onAction: (Post, PostAction) -> Unit,
    modifier: Modifier = Modifier,
    count: Int = 1,
) {
    val excerpt = remember(key1 = post) { post.excerpt() }
    Column(modifier = modifier.fillMaxWidth().clickable { onAction(post, PostAction.OpenThread) }) {
        NotificationSummary(notification = notification, now = now, count = count)
        Text(
            text = excerpt,
            modifier = Modifier.padding(start = BODY_PADDING, end = BODY_PADDING, bottom = BODY_PADDING),
            color = WiredTheme.colors.foreground,
            maxLines = EXCERPT_LINES,
            style = MaterialTheme.typography.bodyMedium,
        )
        val poll = post.poll
        if (notification.type == NotificationType.PollEnded && poll != null) PollResults(poll = poll)
    }
}

/**
 * The actor's avatar, the summary line and the actor's handle; tapping them opens the profile. A follow request
 * has its answer under the handle.
 */
@Composable
private fun AccountBody(
    notification: Notification,
    now: Instant,
    onOpenAccount: (Author) -> Unit,
    followAnswer: FollowAnswer?,
    onAnswerFollowRequest: (Author, FollowAnswer) -> Unit,
    modifier: Modifier = Modifier,
    count: Int = 1,
) {
    val actor = notification.account
    Row(
        modifier = modifier.fillMaxWidth().clickable { onOpenAccount(actor) },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Avatar(
            url = actor.avatarUrl,
            contentDescription = null,
            modifier = Modifier.padding(start = BODY_PADDING).testTag(ACTOR_AVATAR_TAG),
        )
        Column(modifier = Modifier.weight(1f)) {
            NotificationSummary(notification = notification, now = now, isAvatarShown = false, count = count)
            Text(
                text = actor.handle.toString(),
                modifier = Modifier.padding(start = BODY_PADDING, end = BODY_PADDING, bottom = BODY_PADDING),
                color = WiredTheme.colors.dim,
                style = MaterialTheme.typography.labelMedium,
            )
            if (notification.type == NotificationType.FollowRequest) {
                FollowRequestAnswer(
                    answer = followAnswer,
                    onAnswer = { onAnswerFollowRequest(actor, it) },
                    modifier = Modifier.padding(start = BODY_PADDING, end = BODY_PADDING, bottom = BODY_PADDING),
                )
            }
        }
    }
}

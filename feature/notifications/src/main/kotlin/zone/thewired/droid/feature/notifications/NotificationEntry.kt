package zone.thewired.droid.feature.notifications

import zone.thewired.droid.core.model.Author
import zone.thewired.droid.core.model.Notification
import zone.thewired.droid.core.model.Post
import zone.thewired.droid.core.protocol.session.NotificationGroup

/**
 * One row of the notifications list: [notification] is the newest of [count] notifications of its kind about the
 * same thing, caused by its account and by [others].
 */
public data class NotificationEntry(
    /** What tells this row apart from the others in the list. */
    val key: String,
    /** The newest notification of the row; its account is the one shown first. */
    val notification: Notification,
    /** How many notifications the row stands for, at least one. */
    val count: Int,
    /** Further accounts that caused them, newest first; empty for a row of one. */
    val others: List<Author>,
)

/** This row with the post it carries changed by [transform]; a row without a post stays as it is. */
internal fun NotificationEntry.overlay(transform: (Post) -> Post): NotificationEntry =
    notification.post?.let { copy(notification = notification.copy(post = transform(it))) } ?: this

/** This notification as a row of its own. */
internal fun Notification.asEntry(): NotificationEntry =
    NotificationEntry(key = id, notification = this, count = 1, others = emptyList())

/** This group as one row led by its newest account; null for a group without accounts, which has nothing to show. */
internal fun NotificationGroup.asEntry(): NotificationEntry? {
    val lead = accounts.firstOrNull() ?: return null
    return NotificationEntry(
        key = key,
        notification =
            Notification(
                id = newestId,
                type = type,
                createdAt = latestAt,
                account = lead,
                post = post,
                reaction = reaction,
            ),
        count = count,
        others = accounts.drop(n = 1),
    )
}

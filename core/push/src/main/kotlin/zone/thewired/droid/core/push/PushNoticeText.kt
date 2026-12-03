package zone.thewired.droid.core.push

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import zone.thewired.droid.core.model.Notification
import zone.thewired.droid.core.model.NotificationType
import zone.thewired.droid.core.protocol.session.PushNotice
import zone.thewired.droid.core.richtext.PlainExcerpt
import javax.inject.Inject

/**
 * The title of each type. Every title may use the account's name as its first argument; the one for
 * reactions also takes the emoji as its second.
 */
private val TITLES: Map<NotificationType, Int> =
    mapOf(
        NotificationType.Mention to R.string.push_mention,
        NotificationType.Boost to R.string.push_boost,
        NotificationType.Favourite to R.string.push_favourite,
        NotificationType.Reaction to R.string.push_reaction,
        NotificationType.PollEnded to R.string.push_poll,
        NotificationType.PostEdited to R.string.push_edit,
        NotificationType.NewPost to R.string.push_post,
        NotificationType.Follow to R.string.push_follow,
        NotificationType.FollowRequest to R.string.push_follow_request,
        NotificationType.Quote to R.string.push_quote,
        NotificationType.ChatMention to R.string.push_chat,
        NotificationType.Other to R.string.push_other,
    )

/** Writes what a system notification says about a notification fetched from the server. */
public class PushNoticeText
    // Internal so that Hilt's qualifier stays out of the module's public API; only Hilt builds this.
    @Inject
    internal constructor(
        /** Where the strings are read from. */
        @param:ApplicationContext private val context: Context,
    ) {
        /**
         * The notice for [notification]: who did what as the title, the post's excerpt (or the account's
         * handle) as the text.
         */
        public fun notice(notification: Notification): PushNotice =
            PushNotice(
                notificationId = notification.id,
                type = notification.type.name,
                title = title(notification),
                body = notification.body(),
            )

        /** Who did what, in one sentence. */
        private fun title(notification: Notification): String {
            val account = notification.account
            val name = account.displayName.ifBlank { account.handle.toString() }
            return context.getString(TITLES.getValue(notification.type), name, notification.reactedEmoji())
        }

        /** The reacted emoji as text: `:shortcode:` for a custom one, and empty without a reaction. */
        private fun Notification.reactedEmoji(): String {
            val reacted = reaction ?: return ""
            return if (reacted.url != null) ":${reacted.emoji}:" else reacted.emoji
        }

        /** The post's excerpt; without a post, the handle of a follower and nothing for anything else. */
        private fun Notification.body(): String {
            val about = post
            return when {
                about != null -> {
                    PlainExcerpt.from(
                        html = about.content,
                        contentWarning = about.spoilerText,
                        emojis = about.emojis.associate { it.shortcode to it.url },
                    )
                }

                type == NotificationType.Follow || type == NotificationType.FollowRequest -> {
                    account.handle.toString()
                }

                else -> {
                    ""
                }
            }
        }
    }

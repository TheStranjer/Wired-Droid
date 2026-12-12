package zone.thewired.droid.protocol.activitypub.admin.mastodon

/** How each Mastodon action is sent: a path after the account's, or an `action` form type. */
internal sealed interface MastodonUserCall {
    /** `POST …/{id}/<path>`. */
    data class Post(
        /** What follows the account's own path. */
        val path: String,
    ) : MastodonUserCall

    /** `POST …/{id}/action` with `type=<type>`. */
    data class Action(
        /** The kind of moderation action, as Mastodon names it. */
        val type: String,
    ) : MastodonUserCall

    /** `DELETE …/{id}`. */
    data object Remove : MastodonUserCall
}

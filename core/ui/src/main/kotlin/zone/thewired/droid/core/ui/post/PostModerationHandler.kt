package zone.thewired.droid.core.ui.post

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import zone.thewired.droid.core.data.interactions.PostStore
import zone.thewired.droid.core.data.interactions.replace
import zone.thewired.droid.core.logging.LogLevel
import zone.thewired.droid.core.logging.LogSink
import zone.thewired.droid.core.model.AccountKey
import zone.thewired.droid.core.model.Post
import zone.thewired.droid.core.protocol.admin.AdminPostsApi
import zone.thewired.droid.core.protocol.session.AccountSession
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.SessionError

/** The name the moderation handler writes its log lines under. */
private const val LOG_TAG = "PostModeration"

/**
 * Carries out a moderator's request on a post for [account] through its [session]'s admin API: a changed post goes
 * to [store], so every list shows it; a deleted one is dropped from every list. The outcome goes to [send] as a
 * notice or an error.
 */
internal class PostModerationHandler(
    /** The account the posts are read as, or null when its key did not parse. */
    private val account: AccountKey?,
    /** Where changes and deletions are noted for every list. */
    private val store: PostStore,
    /** Opens the account's session. */
    private val session: suspend () -> AccountSession?,
    /** Where the work runs; the screen's view model scope. */
    private val scope: CoroutineScope,
    /** Receives the breadcrumbs. */
    private val log: LogSink,
    /** Hands an event to the screen. */
    private val send: (PostNavigationEvent) -> Unit,
) {
    /** Does what [action] asks on [post]; without a session the reader counts as signed out. */
    fun handle(
        post: Post,
        action: PostModeration,
    ) {
        scope.launch {
            debug("moderation requested: $action")
            val key = account
            val posts = session()?.run { admin.posts }
            if (key == null || posts == null) {
                debug("moderation skipped: no session")
                send(PostNavigationEvent.ShowError(SessionError.Unauthorized))
            } else {
                moderate(key = key, posts = posts, post = post, action = action)
            }
        }
    }

    /** Asks the server for [action] on [post], then updates [key]'s lists and says how it went. */
    private suspend fun moderate(
        key: AccountKey,
        posts: AdminPostsApi,
        post: Post,
        action: PostModeration,
    ) {
        when (action) {
            is PostModeration.SetSensitive -> {
                val notice = if (action.isSensitive) PostNotice.Sensitized else PostNotice.Unsensitized
                changed(
                    key = key,
                    outcome = posts.setSensitive(postId = post.id, isSensitive = action.isSensitive),
                    notice = notice,
                )
            }

            is PostModeration.SetVisibility -> {
                changed(
                    key = key,
                    outcome = posts.setVisibility(postId = post.id, visibility = action.visibility),
                    notice = PostNotice.VisibilityNarrowed,
                )
            }

            PostModeration.Delete -> {
                deleted(key = key, postId = post.id, outcome = posts.delete(post.id))
            }
        }
    }

    /** Shows [outcome]'s post in [key]'s lists with [notice], or its error. */
    private fun changed(
        key: AccountKey,
        outcome: Outcome<Post>,
        notice: PostNotice,
    ) {
        when (outcome) {
            is Outcome.Success -> {
                store.replace(account = key, post = outcome.value)
                debug("moderation done: ${notice.name}")
                send(PostNavigationEvent.Notice(notice))
            }

            is Outcome.Failure -> {
                debug("moderation failed: ${outcome.error}")
                send(PostNavigationEvent.ShowError(outcome.error))
            }
        }
    }

    /** Drops [postId] from [key]'s lists once [outcome] says it is deleted, or shows its error. */
    private fun deleted(
        key: AccountKey,
        postId: String,
        outcome: Outcome<Unit>,
    ) {
        when (outcome) {
            is Outcome.Success -> {
                store.markDeleted(account = key, postId = postId)
                debug("post deleted by moderator")
                send(PostNavigationEvent.Notice(PostNotice.Deleted))
            }

            is Outcome.Failure -> {
                debug("moderator delete failed: ${outcome.error}")
                send(PostNavigationEvent.ShowError(outcome.error))
            }
        }
    }

    /** Writes one step to the log. */
    private fun debug(message: String) {
        log.log(level = LogLevel.Debug, tag = LOG_TAG, message = message)
    }
}

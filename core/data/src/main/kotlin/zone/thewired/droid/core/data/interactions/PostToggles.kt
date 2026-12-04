package zone.thewired.droid.core.data.interactions

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.async
import zone.thewired.droid.core.data.SessionProvider
import zone.thewired.droid.core.logging.LogSink
import zone.thewired.droid.core.model.AccountKey
import zone.thewired.droid.core.model.Post

/** Applies the post store's toggles at once and sends them to the server. */
internal class PostToggles(
    /** Where the local changes live. */
    private val states: PostStates,
    /** Opens the session of an account. */
    private val sessions: SessionProvider,
    /** Where requests run; it outlives every screen. */
    private val scope: CoroutineScope,
    /** Receives the breadcrumbs. */
    private val log: LogSink,
) {
    /**
     * Shows [flip] of [post] for [account] at once. Unless a request for the post is on its way, sends rounds of
     * requests in [scope] until the server holds what the reader last asked for; a tap while one is on its way
     * only records the new intent, which the running rounds pick up, and answers [PostChange.Skipped].
     * [kind] names the change in the log.
     */
    suspend fun toggle(
        account: AccountKey,
        post: Post,
        kind: String,
        flip: (Post) -> Post,
    ): PostChange {
        val posts = states.stateOf(account)
        val current = posts.wanted(post)
        posts.store(flip(current))
        if (!posts.inFlight.add(post.id)) {
            log.debug("$kind queued (${post.id}): a request is on its way")
            return PostChange.Skipped
        }
        log.debug("$kind requested (${post.id})")
        return scope
            .async { posts.sync(base = current, log = log) { sessions.session(account)?.interactions } }
            .await()
    }
}

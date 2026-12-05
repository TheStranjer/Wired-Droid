package zone.thewired.droid.feature.profile

import kotlinx.coroutines.Deferred
import zone.thewired.droid.core.logging.LogSink
import zone.thewired.droid.core.model.Post
import zone.thewired.droid.core.protocol.session.AccountPostsFilter
import zone.thewired.droid.core.protocol.session.AccountSession
import zone.thewired.droid.core.protocol.session.Cursor
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.Page
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.ui.post.PostFeed

/**
 * One page of the posts of [accountId] that [filter] lets through, at [cursor], read through the session this
 * looks up and reconciled with [feed]; without a session the account counts as signed out.
 */
internal suspend fun Deferred<AccountSession?>.loadPosts(
    accountId: String,
    cursor: Cursor?,
    filter: AccountPostsFilter,
    feed: PostFeed,
    log: LogSink,
): Outcome<Page<Post>> {
    log.debug("page requested (${filter.name.lowercase()}, ${if (cursor == null) "first" else "next"})")
    val session = await()
    if (session == null) {
        log.debug("no session for the account")
        return Outcome.Failure(SessionError.Unauthorized)
    }
    val outcome = session.profiles.posts(accountId, cursor, filter = filter).also { log.debug(pageNote(it)) }
    if (outcome is Outcome.Success) feed.reconcile(outcome.value.items)
    return outcome
}

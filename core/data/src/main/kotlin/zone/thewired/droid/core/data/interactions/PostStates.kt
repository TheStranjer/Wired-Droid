package zone.thewired.droid.core.data.interactions

import zone.thewired.droid.core.logging.LogSink
import zone.thewired.droid.core.model.AccountKey
import zone.thewired.droid.core.model.Post
import java.util.concurrent.ConcurrentHashMap

/** What the post store keeps for each account: made on first use, dropped with the account. */
internal class PostStates(
    /** Receives the breadcrumbs. */
    private val log: LogSink,
) {
    /** The posts of each account that has been asked about. */
    private val states = ConcurrentHashMap<AccountKey, AccountPosts>()

    /** The posts of [account], made empty on first use. */
    fun stateOf(account: AccountKey): AccountPosts = states.getOrPut(account) { AccountPosts() }

    /** Keeps [post] as [account]'s local copy, as the server just answered it. */
    fun replace(
        account: AccountKey,
        post: Post,
    ) {
        stateOf(account).store(post)
        log.debug("post replaced (${post.id})")
    }

    /** Drops [account]'s changes and deletions; a screen still holding its old flows sees them emptied. */
    fun forget(account: AccountKey) {
        states.remove(account)?.let { removed ->
            removed.overrides.value = emptyMap()
            removed.deleted.value = emptySet()
        }
        log.debug("account removed, its changes forgotten (${account.server.origin})")
    }
}

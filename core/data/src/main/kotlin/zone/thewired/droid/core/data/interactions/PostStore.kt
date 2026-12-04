package zone.thewired.droid.core.data.interactions

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import zone.thewired.droid.core.data.SessionProvider
import zone.thewired.droid.core.data.StoredAccount
import zone.thewired.droid.core.logging.LogLevel
import zone.thewired.droid.core.logging.LogSink
import zone.thewired.droid.core.model.AccountKey
import zone.thewired.droid.core.model.Post
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.SessionError
import java.util.concurrent.ConcurrentHashMap

/** The tag of the post store's breadcrumbs. */
private const val LOG_TAG = "PostStore"

/**
 * The posts each account changed locally, shared by every screen: a favourite, boost, bookmark, reaction or
 * vote made on one screen shows at once on every screen of the same account, which lays [apply] over the
 * posts it shows. Requests run in [scope], so they finish (and roll back on failure) even after the screen
 * that asked is gone. When an account leaves [accounts], its changes are forgotten.
 */
public class PostStore(
    /** Opens the session of an account. */
    private val sessions: SessionProvider,
    /** Where requests run; it outlives every screen. */
    private val scope: CoroutineScope,
    /** Receives the breadcrumbs. */
    private val log: LogSink,
    /** The signed-in accounts, watched so a removed account's changes go with it. */
    accounts: Flow<List<StoredAccount>> = emptyFlow(),
) {
    /** The local changes of each account that has been asked about. */
    private val states = ConcurrentHashMap<AccountKey, AccountPosts>()

    init {
        scope.launch { accounts.onEachRemoved(::forget) }
    }

    /** The posts [account] changed locally, by id. */
    public fun overrides(account: AccountKey): StateFlow<Map<String, Post>> = stateOf(account).overrides.asStateFlow()

    /** [post] with [account]'s local change laid over it, keeping the row's own boost wrapper. */
    public fun apply(
        account: AccountKey,
        post: Post,
    ): Post = stateOf(account).overrides.value[post.id]?.copy(boost = post.boost) ?: post

    /**
     * Takes [fresh], posts just loaded from the server for [account]: each replaces the local change of its id,
     * so counts and changes made elsewhere show, except while a request for that id is on its way. Posts without
     * a local change are not stored.
     */
    public fun reconcile(
        account: AccountKey,
        fresh: List<Post>,
    ) {
        val posts = stateOf(account)
        val loaded = fresh.associateBy { it.id }
        val replaced = (posts.overrides.value.keys - posts.inFlight).mapNotNull { loaded[it] }
        if (replaced.isNotEmpty()) {
            posts.overrides.update { changes -> changes + replaced.associateBy { it.id } }
            log.debug("fresh copies replaced ${replaced.size} changes")
        }
    }

    /** Flips [account]'s favourite on [post] at once, then asks the server; rolls back on failure. */
    public suspend fun toggleFavourite(
        account: AccountKey,
        post: Post,
    ): PostChange =
        toggle(
            account = account,
            post = post,
            kind = "favourite",
            flip = { current ->
                val isFavourited = !current.isFavourited
                current.copy(
                    isFavourited = isFavourited,
                    favouritesCount = current.favouritesCount.adjustedBy(isFavourited),
                )
            },
        )

    /** Flips [account]'s boost on [post] at once, then asks the server; rolls back on failure. */
    public suspend fun toggleBoost(
        account: AccountKey,
        post: Post,
    ): PostChange =
        toggle(
            account = account,
            post = post,
            kind = "boost",
            flip = { current ->
                val isBoosted = !current.isBoosted
                current.copy(
                    isBoosted = isBoosted,
                    boostsCount = current.boostsCount.adjustedBy(isBoosted),
                )
            },
        )

    /** Flips [account]'s bookmark on [post] at once, then asks the server; rolls back on failure. */
    public suspend fun toggleBookmark(
        account: AccountKey,
        post: Post,
    ): PostChange =
        toggle(
            account = account,
            post = post,
            kind = "bookmark",
            flip = { current -> current.copy(isBookmarked = !current.isBookmarked) },
        )

    /**
     * Adds [account]'s [emoji] reaction to [post], or takes it back when it is already theirs, at once, then asks
     * the server; rolls back on failure. [url] is the image of a custom emoji, null for Unicode.
     */
    public suspend fun toggleReaction(
        account: AccountKey,
        post: Post,
        emoji: String,
        url: String?,
    ): PostChange =
        toggle(
            account = account,
            post = post,
            kind = "reaction",
            flip = { current -> current.copy(reactions = current.reactions.toggled(emoji = emoji, url = url)) },
        )

    /** Votes for [choices] on the poll of [post] as [account] and keeps the poll the server answers. */
    public suspend fun vote(
        account: AccountKey,
        post: Post,
        choices: List<Int>,
    ): PostChange {
        val poll = post.poll ?: return PostChange.Skipped
        log.debug("vote requested (${post.id})")
        val request =
            scope.async { sessions.session(account)?.run { publishing.vote(pollId = poll.id, choices = choices) } }
        return when (val outcome = request.await()) {
            null -> {
                log.debug("no session for the account")
                PostChange.Failed(SessionError.Unauthorized)
            }

            is Outcome.Success -> {
                val voted = apply(account, post).copy(poll = outcome.value)
                stateOf(account).store(voted)
                log.debug("vote answered (${post.id})")
                PostChange.Applied(voted)
            }

            is Outcome.Failure -> {
                log.debug("vote failed: ${outcome.error}")
                PostChange.Failed(outcome.error)
            }
        }
    }

    /** The local changes of [account], made empty on first use. */
    private fun stateOf(account: AccountKey): AccountPosts = states.getOrPut(account) { AccountPosts() }

    /**
     * Shows [flip] of [post] for [account] at once. Unless a request for the post is on its way, sends rounds of
     * requests in [scope] until the server holds what the reader last asked for; a tap while one is on its way
     * only records the new intent, which the running rounds pick up, and answers [PostChange.Skipped].
     * [kind] names the change in the log.
     */
    private suspend fun toggle(
        account: AccountKey,
        post: Post,
        kind: String,
        flip: (Post) -> Post,
    ): PostChange {
        val posts = stateOf(account)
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

    /** Drops [account]'s changes; a screen still holding its old flow sees it emptied. */
    private fun forget(account: AccountKey) {
        states.remove(account)?.run { overrides.value = emptyMap() }
        log.debug("account removed, its changes forgotten (${account.server.origin})")
    }
}

/** Calls [action] for every account seen in these lists and then gone from them. */
internal suspend fun Flow<List<StoredAccount>>.onEachRemoved(action: (AccountKey) -> Unit) {
    var known = emptySet<AccountKey>()
    collect { stored ->
        val current = stored.mapTo(mutableSetOf()) { it.key }
        (known - current).forEach(action)
        known = current
    }
}

/** This count moved by one, up when [isIncrease], never below zero. */
internal fun Int.adjustedBy(isIncrease: Boolean): Int =
    (if (isIncrease) this + 1 else this - 1).coerceAtLeast(minimumValue = 0)

/** Writes [message] as a breadcrumb of the post store. */
internal fun LogSink.debug(message: String) {
    log(level = LogLevel.Debug, tag = LOG_TAG, message = message)
}

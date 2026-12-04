package zone.thewired.droid.core.data.interactions

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.launch
import zone.thewired.droid.core.data.SessionProvider
import zone.thewired.droid.core.data.StoredAccount
import zone.thewired.droid.core.logging.LogLevel
import zone.thewired.droid.core.logging.LogSink
import zone.thewired.droid.core.model.AccountKey
import zone.thewired.droid.core.model.Post
import zone.thewired.droid.core.protocol.session.InteractionApi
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

    /** Flips [account]'s favourite on [post] at once, then asks the server; rolls back on failure. */
    public suspend fun toggleFavourite(
        account: AccountKey,
        post: Post,
    ): PostChange =
        toggle(
            account = account,
            post = post,
            label = "favourite",
            flip = { current ->
                val isFavourited = !current.isFavourited
                current.copy(
                    isFavourited = isFavourited,
                    favouritesCount = current.favouritesCount.adjustedBy(isFavourited),
                )
            },
            request = { flipped -> setFavourite(postId = flipped.id, favourite = flipped.isFavourited) },
        )

    /** Flips [account]'s boost on [post] at once, then asks the server; rolls back on failure. */
    public suspend fun toggleBoost(
        account: AccountKey,
        post: Post,
    ): PostChange =
        toggle(
            account = account,
            post = post,
            label = "boost",
            flip = { current ->
                val isBoosted = !current.isBoosted
                current.copy(
                    isBoosted = isBoosted,
                    boostsCount = current.boostsCount.adjustedBy(isBoosted),
                )
            },
            request = { flipped -> setBoost(postId = flipped.id, boost = flipped.isBoosted) },
        )

    /** Flips [account]'s bookmark on [post] at once, then asks the server; rolls back on failure. */
    public suspend fun toggleBookmark(
        account: AccountKey,
        post: Post,
    ): PostChange =
        toggle(
            account = account,
            post = post,
            label = "bookmark",
            flip = { current -> current.copy(isBookmarked = !current.isBookmarked) },
            request = { flipped -> setBookmark(postId = flipped.id, bookmark = flipped.isBookmarked) },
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
            label = "reaction",
            flip = { current -> current.copy(reactions = current.reactions.toggled(emoji = emoji, url = url)) },
            request = { flipped ->
                setReaction(postId = flipped.id, emoji = emoji, react = flipped.reactions.hasMine(emoji))
            },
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
     * Flips [post] for [account] at once with [flip] and sends [request] in [scope]; [label] names the change in
     * the log. A post with a request on its way is skipped.
     */
    private suspend fun toggle(
        account: AccountKey,
        post: Post,
        label: String,
        flip: (Post) -> Post,
        request: suspend InteractionApi.(Post) -> Outcome<Post>,
    ): PostChange {
        val posts = stateOf(account)
        if (!posts.inFlight.add(post.id)) {
            log.debug("$label skipped (${post.id}): a request is on its way")
            return PostChange.Skipped
        }
        val previous = posts.overrides.value[post.id] ?: post
        val flipped = flip(previous)
        posts.store(flipped)
        log.debug("$label requested (${post.id})")
        val toggle = Toggle(account = account, label = label, previous = previous, flipped = flipped)
        return scope.async { send(posts, toggle, request) }.await()
    }

    /** Sends [request] for [toggle] and stores in [posts] what came of it. */
    private suspend fun send(
        posts: AccountPosts,
        toggle: Toggle,
        request: suspend InteractionApi.(Post) -> Outcome<Post>,
    ): PostChange =
        try {
            when (val outcome = sessions.session(toggle.account)?.run { interactions.request(toggle.flipped) }) {
                null -> {
                    log.debug("no session for the account")
                    posts.store(toggle.previous)
                    PostChange.Failed(SessionError.Unauthorized)
                }

                is Outcome.Success -> {
                    val confirmed = outcome.value.copy(boost = toggle.flipped.boost)
                    posts.store(confirmed)
                    log.debug("${toggle.label} answered (${toggle.flipped.id})")
                    PostChange.Applied(confirmed)
                }

                is Outcome.Failure -> {
                    posts.store(toggle.previous)
                    log.debug("${toggle.label} failed (${toggle.flipped.id}): ${outcome.error}")
                    PostChange.Failed(outcome.error)
                }
            }
        } finally {
            posts.inFlight.remove(toggle.flipped.id)
        }

    /** Drops [account]'s changes; a screen still holding its old flow sees it emptied. */
    private fun forget(account: AccountKey) {
        states.remove(account)?.run { overrides.value = emptyMap() }
        log.debug("account removed, its changes forgotten (${account.server.origin})")
    }

    /** One toggle on its way: whose it is, its log [label], the post before and after the flip. */
    private data class Toggle(
        /** Whose toggle it is. */
        val account: AccountKey,
        /** The name of the change in the log. */
        val label: String,
        /** The post to go back to on failure. */
        val previous: Post,
        /** The post as shown while the request is on its way. */
        val flipped: Post,
    )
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

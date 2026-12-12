package zone.thewired.droid.core.ui.post

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import zone.thewired.droid.core.data.interactions.PostChange
import zone.thewired.droid.core.data.interactions.PostStore
import zone.thewired.droid.core.logging.LogLevel
import zone.thewired.droid.core.logging.LogSink
import zone.thewired.droid.core.model.AccountKey
import zone.thewired.droid.core.model.Post
import zone.thewired.droid.core.model.Scrobble
import zone.thewired.droid.core.protocol.session.AccountSession
import zone.thewired.droid.core.protocol.session.SessionError

/** The name the feed writes its log lines under. */
private const val LOG_TAG = "PostFeed"

/**
 * What a list of posts does with the reader's taps, shared by every screen that shows posts: changes
 * (favourite, boost, bookmark, reaction, vote) go through [store] for [account], so every screen of the account
 * sees them; links are resolved through the account's search; what the overflow menu asks goes to
 * [PostMenuHandler]; everything else becomes a [PostNavigationEvent] handed to [send]. A failed change is
 * handed to [send] as [PostNavigationEvent.ShowError]. Without an [account] (a key that did not parse) every
 * change shows the reader as signed out. While [scope] lives, the feed follows the account's deletions and edits.
 */
public class PostFeed(
    /** The account the posts are read as, or null when its key did not parse. */
    private val account: AccountKey?,
    /** Where the local changes live. */
    private val store: PostStore,
    /** Opens the account's session; asked only when a link needs resolving. */
    private val session: suspend () -> AccountSession?,
    /** Where the work runs; the screen's view model scope. */
    private val scope: CoroutineScope,
    /** Receives the breadcrumbs. */
    private val log: LogSink,
    /** Hands an event to the screen. */
    private val send: (PostNavigationEvent) -> Unit,
) {
    /** The listens to show, by author id, as last emitted; [overlay] reads it. */
    private val listensShown = MutableStateFlow<Map<String, Scrobble>>(emptyMap())

    /** The posts the account changed locally, by id, as the store holds them; empty without an account. */
    private val storeOverrides: Flow<Map<String, Post>> =
        account?.let { store.overrides(it) } ?: flowOf(emptyMap())

    /**
     * The posts the account changed locally, by id; empty without an account. It emits when they change and
     * whenever the listens to show change.
     */
    public val overrides: Flow<Map<String, Post>> =
        combine(storeOverrides, listenSource()) { posts, listens ->
            listensShown.value = listens
            posts
        }

    /** The ids of the account's deleted posts, to drop from the list; empty without an account. */
    public val deleted: Flow<Set<String>> = account?.let { store.deleted(it) } ?: flowOf(emptySet())

    /** The ids of the posts the reader asked to see less like, hidden from this list until [clearHidden]. */
    private val hiddenIds = MutableStateFlow<Set<String>>(emptySet())

    /** The ids of the posts to leave out of the list on screen because the reader asked to see less like them. */
    public val hidden: StateFlow<Set<String>> = hiddenIds.asStateFlow()

    /** Carries out what the overflow menu asks. */
    private val menu =
        PostMenuHandler(
            account = account,
            store = store,
            session = session,
            scope = scope,
            log = log,
            send = send,
            hide = { postId -> hiddenIds.update { it + postId } },
        )

    init {
        if (account != null) {
            scope.launch { store.followDeletions(account) }
        }
    }

    /**
     * [post] with the account's local change laid over it. It also asks for the author's latest listen and
     * shows it when there is a recent one.
     */
    public fun overlay(post: Post): Post {
        val overlaid = account?.let { store.apply(account = it, post = post) } ?: post
        val listens = store.listens ?: return overlaid
        val key = account ?: return overlaid
        listens.request(account = key, authorId = post.author.id)
        return overlaid.copy(authorListen = listensShown.value[post.author.id])
    }

    /** Takes [fresh], posts just loaded from the server, so they replace settled local changes. */
    public fun reconcile(fresh: List<Post>) {
        account?.let { store.reconcile(account = it, fresh = fresh) }
    }

    /** Shows every hidden post again, for when the list on screen changes to another timeline. */
    public fun clearHidden() {
        hiddenIds.value = emptySet()
    }

    /** Does what [action] asks on [post]: changes go to the store, the rest becomes an event. */
    public fun onPostAction(
        post: Post,
        action: PostAction,
    ) {
        when (action) {
            PostAction.ToggleBoost -> {
                change { store.toggleBoost(account = it, post = post) }
            }

            PostAction.ToggleFavourite -> {
                change { store.toggleFavourite(account = it, post = post) }
            }

            PostAction.ToggleBookmark -> {
                change { store.toggleBookmark(account = it, post = post) }
            }

            is PostAction.ToggleReaction -> {
                change { store.toggleReaction(account = it, post = post, emoji = action.emoji, url = action.url) }
            }

            is PostAction.Vote -> {
                change { store.vote(account = it, post = post, choices = action.choices) }
            }

            is PostAction.OpenLink -> {
                scope.launch { send(action.link.toNavigationEvent(search = session()?.search, log = log)) }
            }

            PostAction.OpenThread, is PostAction.OpenQuoted, is PostAction.OpenAuthor, PostAction.Reply,
            PostAction.Quote, is PostAction.OpenEngagement, is PostAction.OpenMedia, PostAction.Edit,
            is PostAction.SaveMedia, is PostAction.ShareMedia,
            -> {
                action.toNavigationEvent(post)?.let(send)
            }

            is PostMenuAction -> {
                menu.handle(post = post, action = action)
            }
        }
    }

    /** Runs [request] for the account in [scope] and shows its failure; without an account shows signed out. */
    private fun change(request: suspend (AccountKey) -> PostChange) {
        val key = account
        if (key == null) {
            debug("no session for the account")
            send(PostNavigationEvent.ShowError(SessionError.Unauthorized))
            return
        }
        scope.launch {
            val change = request(key)
            if (change is PostChange.Failed) send(PostNavigationEvent.ShowError(change.error))
        }
    }

    /** The listens of [account] to show, or none without an account or without listens in the store. */
    private fun listenSource(): Flow<Map<String, Scrobble>> {
        val key = account ?: return flowOf(emptyMap())
        return store.listens?.shown(key) ?: flowOf(emptyMap())
    }

    /** Writes one step to the log. */
    private fun debug(message: String) {
        log.log(level = LogLevel.Debug, tag = LOG_TAG, message = message)
    }
}

package zone.thewired.droid.core.ui.post

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import zone.thewired.droid.core.data.interactions.PostStore
import zone.thewired.droid.core.data.interactions.replace
import zone.thewired.droid.core.logging.LogLevel
import zone.thewired.droid.core.logging.LogSink
import zone.thewired.droid.core.model.AccountKey
import zone.thewired.droid.core.model.Post
import zone.thewired.droid.core.protocol.session.AccountSession
import zone.thewired.droid.core.protocol.session.DiscoveryApi
import zone.thewired.droid.core.protocol.session.InteractionApi
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.ProfileApi
import zone.thewired.droid.core.protocol.session.PublishingApi
import zone.thewired.droid.core.protocol.session.SessionError

/** The name the menu handler writes its log lines under. */
private const val LOG_TAG = "PostMenu"

/**
 * Carries out what a post's overflow menu asks, for [account] through its [session]: deleting goes to the
 * server and then to [store], so every list drops the post; pinning and unpinning go to the server, whose
 * answer [store] shows in every list; muting and blocking its author go to the server only, which leaves their
 * posts out from the next load; a report goes to the server too. Show less goes to the server, then [hide]
 * drops the post from the list on screen. A moderator's requests go to [PostModerationHandler]. The outcome
 * goes to [send] as a notice or an error.
 */
internal class PostMenuHandler(
    /** The account the posts are read as, or null when its key did not parse. */
    private val account: AccountKey?,
    /** Where deletions and pin changes are noted for every list. */
    private val store: PostStore,
    /** Opens the account's session. */
    private val session: suspend () -> AccountSession?,
    /** Where the work runs; the screen's view model scope. */
    private val scope: CoroutineScope,
    /** Receives the breadcrumbs. */
    private val log: LogSink,
    /** Hands an event to the screen. */
    private val send: (PostNavigationEvent) -> Unit,
    /** Hides the post with this id from the list on screen. */
    private val hide: (String) -> Unit,
) {
    /** Carries out what a moderator asks. */
    private val moderation =
        PostModerationHandler(
            account = account,
            store = store,
            session = session,
            scope = scope,
            log = log,
            send = send,
        )

    /** Does what [action] asks on [post]. */
    fun handle(
        post: Post,
        action: PostMenuAction,
    ) {
        when (action) {
            PostMenuAction.Delete -> {
                delete(post)
            }

            PostMenuAction.TogglePin -> {
                togglePin(post)
            }

            PostMenuAction.MuteAuthor -> {
                askProfiles(notice = PostNotice.AuthorMuted) { it.setMuting(accountId = post.author.id, mute = true) }
            }

            PostMenuAction.BlockAuthor -> {
                askProfiles(notice = PostNotice.AuthorBlocked) {
                    it.setBlocking(accountId = post.author.id, block = true)
                }
            }

            PostMenuAction.ShowLess -> {
                showLess(post)
            }

            is PostMenuAction.Report -> {
                askProfiles(notice = PostNotice.Reported) { profiles ->
                    profiles.report(
                        accountId = post.author.id,
                        postIds = listOf(post.id),
                        comment = action.comment,
                        isForwarded = action.isForwarded,
                    )
                }
            }

            is PostModeration -> {
                moderation.handle(post = post, action = action)
            }
        }
    }

    /** Asks the account's profiles to [change] something about an author, then sends [notice] or the error. */
    private fun askProfiles(
        notice: PostNotice,
        change: suspend (ProfileApi) -> Outcome<*>,
    ) {
        scope.launch {
            debug("${notice.name} requested")
            val profiles = session()?.profiles
            if (profiles == null) {
                debug("${notice.name} skipped: no session")
                send(PostNavigationEvent.ShowError(SessionError.Unauthorized))
            } else {
                when (val outcome = change(profiles)) {
                    is Outcome.Success -> {
                        send(PostNavigationEvent.Notice(notice))
                        debug("${notice.name} done")
                    }

                    is Outcome.Failure -> {
                        send(PostNavigationEvent.ShowError(outcome.error))
                        debug("${notice.name} failed: ${outcome.error}")
                    }
                }
            }
        }
    }

    /** Deletes [post] as the account; without a session the reader counts as signed out. */
    private fun delete(post: Post) {
        scope.launch {
            debug("delete requested")
            val key = account
            val publishing = session()?.publishing
            if (key == null || publishing == null) {
                debug("delete skipped: no session")
                send(PostNavigationEvent.ShowError(SessionError.Unauthorized))
            } else {
                deleteOnServer(key = key, publishing = publishing, postId = post.id)
            }
        }
    }

    /** Deletes the post [postId] on the server, then drops it from [key]'s lists and says how it went. */
    private suspend fun deleteOnServer(
        key: AccountKey,
        publishing: PublishingApi,
        postId: String,
    ) {
        when (val outcome = publishing.delete(postId)) {
            is Outcome.Success -> {
                store.markDeleted(account = key, postId = postId)
                debug("post deleted")
                send(PostNavigationEvent.Notice(PostNotice.Deleted))
            }

            is Outcome.Failure -> {
                debug("delete failed: ${outcome.error}")
                send(PostNavigationEvent.ShowError(outcome.error))
            }
        }
    }

    /** Pins [post] or unpins it, stores the server's answer for every list, and says which. */
    private fun togglePin(post: Post) {
        scope.launch {
            debug("pin change requested (${!post.isPinned})")
            val key = account
            val interactions = session()?.interactions
            if (key == null || interactions == null) {
                debug("pin change skipped: no session")
                send(PostNavigationEvent.ShowError(SessionError.Unauthorized))
            } else {
                pinOnServer(key = key, interactions = interactions, post = post)
            }
        }
    }

    /** Asks the server to flip [post]'s pin, then stores its answer for [key]'s lists and says how it went. */
    private suspend fun pinOnServer(
        key: AccountKey,
        interactions: InteractionApi,
        post: Post,
    ) {
        when (val outcome = interactions.setPinned(postId = post.id, pin = !post.isPinned)) {
            is Outcome.Success -> {
                store.replace(account = key, post = outcome.value)
                val notice = if (outcome.value.isPinned) PostNotice.Pinned else PostNotice.Unpinned
                debug("pin change done: ${notice.name}")
                send(PostNavigationEvent.Notice(notice))
            }

            is Outcome.Failure -> {
                debug("pin change failed: ${outcome.error}")
                send(PostNavigationEvent.ShowError(outcome.error))
            }
        }
    }

    /** Asks for fewer posts like [post]; without a session the reader counts as signed out. */
    private fun showLess(post: Post) {
        scope.launch {
            debug("show less requested")
            val discovery = session()?.discovery
            if (discovery == null) {
                debug("show less skipped: no session")
                send(PostNavigationEvent.ShowError(SessionError.Unauthorized))
            } else {
                showLessOnServer(discovery = discovery, postId = post.id)
            }
        }
    }

    /** Tells the server to show less like the post [postId], then hides it and says how it went. */
    private suspend fun showLessOnServer(
        discovery: DiscoveryApi,
        postId: String,
    ) {
        when (val outcome = discovery.showLess(postId)) {
            is Outcome.Success -> {
                hide(postId)
                debug("show less done")
                send(PostNavigationEvent.Notice(PostNotice.ShownLess))
            }

            is Outcome.Failure -> {
                debug("show less failed: ${outcome.error}")
                send(PostNavigationEvent.ShowError(outcome.error))
            }
        }
    }

    /** Writes one step to the log. */
    private fun debug(message: String) {
        log.log(level = LogLevel.Debug, tag = LOG_TAG, message = message)
    }
}

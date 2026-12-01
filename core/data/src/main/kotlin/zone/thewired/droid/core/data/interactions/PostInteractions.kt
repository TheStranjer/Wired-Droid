package zone.thewired.droid.core.data.interactions

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import zone.thewired.droid.core.model.Post
import zone.thewired.droid.core.protocol.session.InteractionApi
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.SessionError
import java.util.concurrent.ConcurrentHashMap

/**
 * Optimistic favourite, boost and bookmark toggles shared by every post list.
 *
 * Paged lists are immutable snapshots, so a screen maps its rows through [apply] and this class
 * keeps the locally updated posts in [overrides].
 */
public class PostInteractions(
    private val interactions: InteractionApi,
    private val scope: CoroutineScope,
) {
    private val overridesState = MutableStateFlow<Map<String, Post>>(emptyMap())
    private val errorsFlow = MutableSharedFlow<SessionError>(replay = 0, extraBufferCapacity = ERROR_BUFFER)
    private val inFlight: MutableSet<String> = ConcurrentHashMap.newKeySet()

    /** The locally updated posts, keyed by [Post.id]. */
    public val overrides: StateFlow<Map<String, Post>> = overridesState.asStateFlow()

    /** The failures of toggles, so a screen can tell the user; nothing is replayed to late collectors. */
    public val errors: SharedFlow<SessionError> = errorsFlow.asSharedFlow()

    /** Flips the favourite on [post] at once, then asks the server; rolls back and emits an error on failure. */
    public fun toggleFavourite(post: Post) {
        toggle(
            post = post,
            flip = { current ->
                val isFavourited = !current.isFavourited
                current.copy(
                    isFavourited = isFavourited,
                    favouritesCount = current.favouritesCount.adjustedBy(isFavourited),
                )
            },
            request = { flipped -> interactions.setFavourite(postId = flipped.id, favourite = flipped.isFavourited) },
        )
    }

    /** Flips the boost on [post] at once, then asks the server; rolls back and emits an error on failure. */
    public fun toggleBoost(post: Post) {
        toggle(
            post = post,
            flip = { current ->
                val isBoosted = !current.isBoosted
                current.copy(
                    isBoosted = isBoosted,
                    boostsCount = current.boostsCount.adjustedBy(isBoosted),
                )
            },
            request = { flipped -> interactions.setBoost(postId = flipped.id, boost = flipped.isBoosted) },
        )
    }

    /** Flips the bookmark on [post] at once, then asks the server; rolls back and emits an error on failure. */
    public fun toggleBookmark(post: Post) {
        toggle(
            post = post,
            flip = { current -> current.copy(isBookmarked = !current.isBookmarked) },
            request = { flipped -> interactions.setBookmark(postId = flipped.id, bookmark = flipped.isBookmarked) },
        )
    }

    /**
     * Adds the reader's [emoji] reaction to [post], or takes it back when it is already theirs, at once, then asks
     * the server; rolls back and emits an error on failure. [url] is the image of a custom emoji, null for Unicode.
     */
    public fun toggleReaction(
        post: Post,
        emoji: String,
        url: String?,
    ) {
        toggle(
            post = post,
            flip = { current -> current.copy(reactions = current.reactions.toggled(emoji = emoji, url = url)) },
            request = { flipped ->
                interactions.setReaction(
                    postId = flipped.id,
                    emoji = emoji,
                    react = flipped.reactions.hasMine(emoji),
                )
            },
        )
    }

    /** Returns [post] with its local update laid over it, keeping the list row's own boost wrapper. */
    public fun apply(post: Post): Post = overridesState.value[post.id]?.copy(boost = post.boost) ?: post

    private fun toggle(
        post: Post,
        flip: (Post) -> Post,
        request: suspend (Post) -> Outcome<Post>,
    ) {
        if (!inFlight.add(post.id)) return
        val previous = overridesState.value[post.id] ?: post
        val flipped = flip(previous)
        store(flipped)
        scope.launch {
            try {
                when (val outcome = request(flipped)) {
                    is Outcome.Success -> {
                        store(outcome.value.copy(boost = flipped.boost))
                    }

                    is Outcome.Failure -> {
                        store(previous)
                        errorsFlow.emit(outcome.error)
                    }
                }
            } finally {
                inFlight.remove(post.id)
            }
        }
    }

    private fun store(post: Post) {
        overridesState.update { it + (post.id to post) }
    }

    private fun Int.adjustedBy(isIncrease: Boolean): Int =
        (if (isIncrease) this + 1 else this - 1).coerceAtLeast(minimumValue = 0)

    private companion object {
        /** How many errors wait for a slow collector before the oldest are dropped. */
        const val ERROR_BUFFER = 8
    }
}

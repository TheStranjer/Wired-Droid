package zone.thewired.droid.core.data.interactions

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import zone.thewired.droid.core.model.Post
import java.util.concurrent.ConcurrentHashMap

/** The local changes of one account's posts. */
internal class AccountPosts {
    /** The locally changed posts, by [Post.id]. */
    val overrides = MutableStateFlow<Map<String, Post>>(emptyMap())

    /** The ids of the account's posts deleted since the app started. */
    val deleted = MutableStateFlow<Set<String>>(emptySet())

    /** The ids of the posts a request is on its way for. */
    val inFlight: MutableSet<String> = ConcurrentHashMap.newKeySet()

    /** [post] as the reader wants it: the local copy of its id, or [post] itself when there is none. */
    fun wanted(post: Post): Post = overrides.value[post.id] ?: post

    /** Keeps [post] as the local copy of its id. */
    fun store(post: Post) {
        overrides.update { it + (post.id to post) }
    }
}

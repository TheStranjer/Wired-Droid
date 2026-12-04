package zone.thewired.droid.feature.thread

import zone.thewired.droid.core.model.Post
import zone.thewired.droid.core.ui.post.PostAction

/** What the thread screen can ask for, bundled so the screen takes one parameter for them. */
internal data class ThreadActions(
    /** Does what the reader asked of this post. */
    val onAction: (Post, PostAction) -> Unit,
    /** Loads the thread again after a failed load. */
    val onRetry: () -> Unit,
    /** Fetches the thread again while the shown copy stays. */
    val onRefresh: () -> Unit,
    /** Leaves the thread. */
    val onBack: () -> Unit,
)

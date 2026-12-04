package zone.thewired.droid.feature.search

import zone.thewired.droid.core.model.Post
import zone.thewired.droid.core.ui.post.PostAction

/** What the search screen can ask for, bundled so the screen takes one parameter for them. */
internal data class SearchActions(
    /** Opens the profile of the account with this id. */
    val onOpenAccount: (accountId: String) -> Unit,
    /** Opens the timeline of this hashtag, given without its leading `#`. */
    val onOpenHashtag: (name: String) -> Unit,
    /** Does something with a post, such as favouriting it. */
    val onAction: (Post, PostAction) -> Unit,
    /** Runs the current query again after a failure. */
    val onRetry: () -> Unit,
    /** Runs the query again while the results stay. */
    val onRefresh: () -> Unit,
)

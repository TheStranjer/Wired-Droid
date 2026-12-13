package zone.thewired.droid.feature.timeline

import zone.thewired.droid.core.model.Post
import zone.thewired.droid.core.protocol.session.ConnectedConsent
import zone.thewired.droid.core.protocol.session.TimelineKind
import zone.thewired.droid.core.ui.post.PostAction

/** What the timeline screen can ask for, bundled so the screen takes one parameter for them. */
internal data class TimelineActions(
    /** Switches to another timeline of the account. */
    val onSelectKind: (TimelineKind) -> Unit,
    /** Loads the newest posts again. */
    val onRefresh: () -> Unit,
    /** Does something with a post, such as favouriting it. */
    val onAction: (Post, PostAction) -> Unit,
    /** Opens the composer for a new post. */
    val onCompose: () -> Unit,
    /** Loads the list again to show the posts that arrived while it was open. */
    val onShowNew: () -> Unit,
    /** Opens the scrobble form. */
    val onScrobble: () -> Unit,
    /** Opens the management of the reader's lists, or null where none is offered. */
    val onOpenLists: (() -> Unit)? = null,
    /** Picks or unpicks a tag in the interest picker. */
    val onToggleInterest: (String) -> Unit = {},
    /** Follows the tags picked in the interest picker. */
    val onFollowInterests: () -> Unit = {},
    /** Hides the interest picker. */
    val onSkipInterests: () -> Unit = {},
    /** Saves how far the reader opts in to Connected. */
    val onChooseConsent: (ConnectedConsent) -> Unit = {},
    /** Puts off the Connected consent question. */
    val onPostponeConsent: () -> Unit = {},
)

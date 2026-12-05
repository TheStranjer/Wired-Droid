package zone.thewired.droid.feature.timeline

import zone.thewired.droid.core.ui.post.PostNavigation

/** Where a timeline can send the reader; the app shell decides what each destination is. */
public data class TimelineNavigation(
    /** Where the posts of the timeline send the reader. */
    val post: PostNavigation,
    /** Opens the composer for a new post. */
    val onCompose: () -> Unit,
    /** Opens the scrobble form, to post what is playing. */
    val onScrobble: () -> Unit,
    /** Opens the management of the reader's lists, or null where the timeline offers none. */
    val onOpenLists: (() -> Unit)? = null,
)

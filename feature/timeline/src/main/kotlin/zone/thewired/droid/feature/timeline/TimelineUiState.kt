package zone.thewired.droid.feature.timeline

import zone.thewired.droid.core.model.Post
import zone.thewired.droid.core.model.hasViewerInteracted
import zone.thewired.droid.core.protocol.session.ConnectedPreferences
import zone.thewired.droid.core.protocol.session.TimelineKind
import zone.thewired.droid.core.protocol.session.TimelineList

/** What the timeline screen shows besides its posts. */
public data class TimelineUiState(
    /** The timeline being shown. */
    val kind: TimelineKind,
    /** How many new posts arrived on the home timeline that the list does not show yet. */
    val newCount: Int = 0,
    /** Whether the account's server keeps listens, so the other ways to post include a scrobble. */
    val isScrobbleAvailable: Boolean = false,
    /** The reader's lists, offered in the switcher after home, local and federated; empty until they load. */
    val lists: List<TimelineList> = emptyList(),
    /** The discovery timeline the server offers in the switcher, Connected or trending, or null when it offers none. */
    val discovery: TimelineKind? = null,
    /** The interest picker to show on the Connected timeline, or null when there is none to show. */
    val interests: InterestPickerState? = null,
    /**
     * The post to bring to the top of the screen once, when the home timeline opens or the app moves the reader
     * there; null when there is none.
     */
    val restoreKey: String? = null,
    /** The version of the server's home marker the place was taken from; null when it came from the device. */
    val markerVersion: Long? = null,
    /** Grows when the list on screen has to start anew rather than carry its posts over. */
    val listGeneration: Int = 0,
    /** The reader's Connected preferences, or null until they were read. */
    val connectedPreferences: ConnectedPreferences? = null,
    /** Whether the reader put off the consent question. */
    val isConsentPostponed: Boolean = false,
    /**
     * The posts of Connected seen before the list was last refreshed, by id; the others are marked new. Empty when
     * none is to be marked.
     */
    val seenBefore: Set<String> = emptySet(),
    /** The posts the reader acted on in this timeline since it was opened, by id; never marked new. */
    val interacted: Set<String> = emptySet(),
)

/**
 * Whether [post] is to be marked new: on Connected, not among the posts seen before, and not acted on by the reader,
 * whether since the timeline was opened or as the server reports it (favourited, boosted, bookmarked, reacted to or
 * voted in). Where nothing was seen before, nothing is marked, so an all-new timeline is not covered in labels.
 */
internal fun TimelineUiState.isNew(post: Post): Boolean =
    kind == TimelineKind.Connected &&
        seenBefore.isNotEmpty() &&
        post.id !in seenBefore &&
        post.id !in interacted &&
        !post.hasViewerInteracted()

/** Whether the reader is to be asked now how far to opt in: on Connected, not chosen yet and not put off. */
internal fun TimelineUiState.isConsentAsked(): Boolean =
    kind == TimelineKind.Connected &&
        connectedPreferences != null &&
        connectedPreferences.consent == null &&
        !isConsentPostponed

package zone.thewired.droid.feature.timeline

/** The interest picker offered on the Connected timeline to a reader who follows no tags. */
public data class InterestPickerState(
    /** The trending tags offered, without `#`, most trending first. */
    val tags: List<String>,
    /** The tags the reader picked. */
    val chosen: Set<String> = emptySet(),
    /** Whether the picked tags are being followed right now. */
    val isFollowing: Boolean = false,
)

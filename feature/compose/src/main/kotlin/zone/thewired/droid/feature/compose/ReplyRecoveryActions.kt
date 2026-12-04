package zone.thewired.droid.feature.compose

/** What the reader can do when the post being answered could not be loaded. */
internal data class ReplyRecoveryActions(
    /** Loads the post being answered again. */
    val onRetry: () -> Unit,
    /** Goes on without it, followers only. */
    val onContinue: () -> Unit,
    /** Keeps the unchecked reply followers only. */
    val onKeepFollowersOnly: () -> Unit,
    /** Makes the unchecked reply public. */
    val onMakePublic: () -> Unit,
    /** Throws the draft away. */
    val onDiscard: () -> Unit,
)

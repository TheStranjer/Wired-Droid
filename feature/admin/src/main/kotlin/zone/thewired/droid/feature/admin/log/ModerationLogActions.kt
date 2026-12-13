package zone.thewired.droid.feature.admin.log

/** What the reader can do on the moderation log screen. */
public data class ModerationLogActions(
    /** Leaves the screen. */
    val onBack: () -> Unit,
    /** Narrows the log by the typed search. */
    val onSearch: () -> Unit,
)

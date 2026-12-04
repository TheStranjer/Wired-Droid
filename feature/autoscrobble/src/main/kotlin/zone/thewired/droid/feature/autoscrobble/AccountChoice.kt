package zone.thewired.droid.feature.autoscrobble

/** One account in the choice. */
public data class AccountChoice(
    /** Its storage key. */
    val key: String,
    /** Its handle, `@user@host`. */
    val handle: String,
    /** Whether the reader ticked it. */
    val isChosen: Boolean,
)

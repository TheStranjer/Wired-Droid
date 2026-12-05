package zone.thewired.droid.feature.autoscrobble

/** One account in the settings. */
public data class AccountRow(
    /** Its storage key. */
    val key: String,
    /** Its handle, `@user@host`. */
    val handle: String,
    /** Whether it takes listens at all. */
    val isOn: Boolean,
    /** The packages it takes listens from. */
    val players: Set<String>,
    /** The packages whose app name goes with its listens. */
    val namedPlayers: Set<String> = emptySet(),
)

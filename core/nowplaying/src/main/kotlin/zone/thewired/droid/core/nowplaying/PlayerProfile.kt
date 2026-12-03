package zone.thewired.droid.core.nowplaying

/** What the app knows about one player. */
public data class PlayerProfile(
    /** The app's package name. */
    val packageName: String,
    /** What sort of app it is. */
    val kind: PlayerKind,
    /** Its mode until the reader picks one. */
    val defaultMode: PlayerMode,
    /** Its known oddities. */
    val quirks: Set<PlayerQuirk> = emptySet(),
)

/** Whether this player is never scrobbled, whatever the reader chose: voice notes are private. */
public val PlayerProfile.isIgnored: Boolean get() = kind == PlayerKind.VoiceNotes

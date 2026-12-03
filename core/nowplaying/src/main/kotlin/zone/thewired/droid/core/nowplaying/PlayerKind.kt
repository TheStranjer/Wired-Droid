package zone.thewired.droid.core.nowplaying

/** What sort of app a player is; it decides how its fields are read and where it ranks. */
public enum class PlayerKind {
    /** A music app whose fields hold the real title, artist and album. */
    Music,

    /** A video app: the artist field holds the uploading channel, and the title often holds the artist. */
    Video,

    /** A podcast app: the title is the episode, the artist the show. */
    Podcast,

    /** A radio app: the fields may hold the station rather than the song. */
    Radio,

    /** A messenger whose voice notes play through a media session; never scrobbled. */
    VoiceNotes,

    /** An app the catalogue does not know. */
    Unknown,
}

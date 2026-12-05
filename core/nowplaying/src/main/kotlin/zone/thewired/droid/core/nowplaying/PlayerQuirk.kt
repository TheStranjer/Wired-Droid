package zone.thewired.droid.core.nowplaying

/** A known oddity in what an app reports. */
public enum class PlayerQuirk {
    /** Appends ` • Smart Shuffle` (or similar) to the artist of tracks it shuffled in. */
    SmartShuffleSuffix,

    /** A music app where uploads put the uploader in the artist field, so the artist is only a guess. */
    ArtistIsUploader,

    /** Exposes the playing item's ID only on its active queue item. */
    IdInQueue,
}

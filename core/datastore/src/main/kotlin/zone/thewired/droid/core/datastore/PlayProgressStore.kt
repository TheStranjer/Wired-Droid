package zone.thewired.droid.core.datastore

/** Keeps the plays in progress, so that they outlive the app's process. */
public interface PlayProgressStore {
    /** What was last saved, or null when nothing (or nothing readable) was. */
    public suspend fun saved(): SavedPlays?

    /** Replaces what was saved with [plays]. */
    public suspend fun save(plays: SavedPlays)

    /** Forgets what was saved. */
    public suspend fun clear()
}

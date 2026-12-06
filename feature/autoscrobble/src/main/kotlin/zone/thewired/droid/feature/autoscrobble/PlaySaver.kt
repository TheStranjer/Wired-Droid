package zone.thewired.droid.feature.autoscrobble

import zone.thewired.droid.core.datastore.PlayProgressStore
import zone.thewired.droid.core.logging.LogLevel
import zone.thewired.droid.core.logging.LogSink

/** Keeps the plays of [board] in [store], so that they outlive the app's process. Writes breadcrumbs to [log]. */
internal class PlaySaver(
    /** Where the plays are kept. */
    private val store: PlayProgressStore,
    /** What the players do. */
    private val board: PlayerBoard,
    /** Where the breadcrumbs go. */
    private val log: LogSink,
) {
    /** Puts the saved plays back on the board; answers whether anything was saved. */
    suspend fun restore(): Boolean {
        val saved = store.saved() ?: return false
        board.restore(saved)
        return true
    }

    /** Saves the plays as they are now. */
    suspend fun save() {
        val saved = board.progress()
        store.save(saved)
        // Debug, because this happens every 30 s while something plays.
        log.log(level = LogLevel.Debug, tag = NOW_PLAYING_TAG, message = "saved ${saved.plays.size} plays")
    }

    /** Forgets the saved plays. */
    suspend fun clear() {
        store.clear()
    }
}

package zone.thewired.droid.feature.autoscrobble

import zone.thewired.droid.core.data.listens.ListenDelivery
import zone.thewired.droid.core.datastore.PlayProgressStore
import zone.thewired.droid.core.logging.LogSink
import javax.inject.Inject

/** Where what the auto-scrobbler makes goes: counted listens to be posted, and the plays in progress to be kept. */
internal class ListenOutput
    @Inject
    constructor(
        /** Queues and posts the listens. */
        val delivery: ListenDelivery,
        /** Names the apps. */
        val labels: PlayerLabels,
        /** Keeps the plays in progress for the app's next process. */
        val progress: PlayProgressStore,
    ) {
        /** Keeps the plays of [board] in [progress], writing breadcrumbs to [log]. */
        fun saver(
            board: PlayerBoard,
            log: LogSink,
        ): PlaySaver = PlaySaver(store = progress, board = board, log = log)
    }

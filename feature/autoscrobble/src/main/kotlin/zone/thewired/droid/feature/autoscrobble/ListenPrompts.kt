package zone.thewired.droid.feature.autoscrobble

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import zone.thewired.droid.core.data.listens.ListenDelivery
import zone.thewired.droid.core.data.listens.ListenQueue
import zone.thewired.droid.core.data.listens.PendingListen
import zone.thewired.droid.core.data.sync.ApplicationScope
import zone.thewired.droid.core.logging.LogLevel
import zone.thewired.droid.core.logging.LogSink
import javax.inject.Inject
import javax.inject.Singleton

/** The name this class writes its log lines under. */
private const val LOG_TAG = "ListenPrompts"

/**
 * Runs while the app does: posts listens that waited for the network, and shows a notification for each listen
 * waiting to be checked while the app is not visible, removing it once the listen is posted or skipped. While the
 * app is not visible and players compete, one more notification asks the reader to pick one.
 */
@Singleton
public class ListenPrompts
    @Inject
    internal constructor(
        /** Where listens wait. */
        private val queue: ListenQueue,
        /** Posts the confirmed listens. */
        private val delivery: ListenDelivery,
        /** Tells whether the app is in front of the reader. */
        private val visibility: AppVisibility,
        /** The players competing to count. */
        private val contest: PlayerContest,
        /** Shows and removes the notifications. */
        private val notifier: ListenNotifier,
        /** The scope the prompts run in. */
        @param:ApplicationScope private val scope: CoroutineScope,
        /** Receives the breadcrumbs. */
        private val log: LogSink,
    ) {
        /** Whether [start] has run. */
        public var isStarted: Boolean = false
            private set

        /** The ids of the listens a notification was shown for and not yet removed. */
        private val shown: MutableSet<String> = mutableSetOf()

        /** Starts; later calls do nothing. */
        public fun start() {
            if (isStarted) return
            isStarted = true
            scope.launch { delivery.flush() }
            scope.launch {
                combine(queue.listens, visibility.visible) { listens, isVisible ->
                    listens.filterNot { it.isConfirmed } to isVisible
                }.collect { (waiting, isVisible) -> sync(waiting = waiting, isVisible = isVisible) }
            }
            scope.launch {
                combine(contest.contested, visibility.visible) { players, isVisible ->
                    players.isNotEmpty() && !isVisible
                }.distinctUntilChanged()
                    .collect { isAsking -> ask(isAsking) }
            }
        }

        /** Shows the notification that asks for a player while [isAsking], and removes it otherwise. */
        private fun ask(isAsking: Boolean) {
            if (isAsking) notifier.showChoice() else notifier.cancelChoice()
            debug("choice notification shown=$isAsking")
        }

        /** Brings the notifications in line with the [waiting] listens; none are new while [isVisible]. */
        private fun sync(
            waiting: List<PendingListen>,
            isVisible: Boolean,
        ) {
            val handled = shown - waiting.map { it.id }.toSet()
            handled.forEach { id ->
                notifier.cancel(id)
                shown -= id
                debug("removed $id")
            }
            val fresh = if (isVisible) emptyList() else waiting.filterNot { it.id in shown }
            fresh.forEach { listen ->
                notifier.show(listen)
                shown += listen.id
            }
            debug("waiting: ${waiting.size}, visible=$isVisible, shown ${fresh.size} new")
        }

        /** Writes one step to the log. */
        private fun debug(message: String) {
            log.log(level = LogLevel.Debug, tag = LOG_TAG, message = message)
        }
    }

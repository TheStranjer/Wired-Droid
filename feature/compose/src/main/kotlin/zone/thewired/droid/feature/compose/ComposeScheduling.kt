package zone.thewired.droid.feature.compose

import kotlinx.coroutines.flow.update
import kotlin.time.Instant

/** Schedules the post for [at], or for the earliest allowed time when [at] is sooner. */
public fun ComposeViewModel.schedule(at: Instant) {
    val earliest = earliestSchedule(clock.now())
    mutableState.update { it.copy(scheduledAt = maxOf(a = at, b = earliest)) }
    debug(if (at < earliest) "schedule moved to the earliest time" else "schedule set")
}

/** Sends the post at once again. */
public fun ComposeViewModel.clearSchedule() {
    mutableState.update { it.copy(scheduledAt = null) }
    debug("schedule cleared")
}

/** Drops a restored schedule that is now sooner than the earliest allowed time. */
internal fun ComposeViewModel.dropPassedSchedule() {
    val at = mutableState.value.scheduledAt ?: return
    if (at >= earliestSchedule(clock.now())) return
    mutableState.update { it.copy(scheduledAt = null) }
    debug("restored schedule passed: cleared")
}

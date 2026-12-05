package zone.thewired.droid.feature.compose

import kotlin.time.Instant

/** What the reader can do with the schedule of the draft, bundled so the screen takes one parameter for them. */
public data class ScheduleActions(
    /** Schedules the post for the picked time. */
    val onPick: (Instant) -> Unit,
    /** Sends the post at once again. */
    val onClear: () -> Unit,
)
